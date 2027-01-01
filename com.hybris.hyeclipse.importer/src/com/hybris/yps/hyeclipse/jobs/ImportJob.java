/*******************************************************************************
 * Copyright 2020 SAP
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 ******************************************************************************/
package com.hybris.yps.hyeclipse.jobs;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.IWorkspaceDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.MultiStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jdt.launching.IVMInstall;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.services.ISourceProviderService;

import com.hybris.hyeclipse.commons.config.SystemConfig;
import com.hybris.hyeclipse.commons.typesystem.TypeSystemIndex;
import com.hybris.yps.hyeclipse.Activator;
import com.hybris.yps.hyeclipse.CommandState;
import com.hybris.yps.hyeclipse.preferences.AntJavaRuntime;
import com.hybris.yps.hyeclipse.utils.FixProjectsUtils;
import com.hybris.yps.hyeclipse.utils.Importer;
import com.hybris.yps.hyeclipse.utils.ProjectJavaRuntime;
import com.hybris.yps.hyeclipse.utils.ProjectSourceJob;
import com.hybris.yps.hyeclipse.utils.ShellImporter;
import com.hybris.yps.hyeclipse.wizards.ImportJobData;
import com.hybris.yps.hyeclipse.wizards.Messages;

/** Imports a Commerce platform and runs follow-up work only after success. */
public class ImportJob extends Job {

	private static final long POLL_INTERVAL_MILLIS = 100;
	private static final long SHUTDOWN_TIMEOUT_SECONDS = 15;

	private final ImportJobData data;
	private final File sourceArchive;
	private SystemConfig systemConfig;
	private IVMInstall javaRuntime;
	private File javaHome;

	/**
	 * @param data selected platform and import options
	 */
	public ImportJob(final ImportJobData data) {
		this(data, null);
	}

	/**
	 * @param data selected platform and import options
	 * @param sourceArchive optional archive to attach after import
	 */
	public ImportJob(final ImportJobData data, final File sourceArchive) {
		super(Messages.ImportPlatformWizard_import_job_title);
		this.data = data;
		this.sourceArchive = sourceArchive;
	}

	@Override
	public IStatus run(final IProgressMonitor monitor) {
		try (final ProjectJavaRuntime.ChangeScope change = ProjectJavaRuntime.beginChange(monitor)) {
			return runImport(monitor);
		} catch (OperationCanceledException e) {
			monitor.done();
			return Status.CANCEL_STATUS;
		} catch (InterruptedException e) {
			monitor.done();
			Thread.currentThread().interrupt();
			return Status.CANCEL_STATUS;
		}
	}

	private IStatus runImport(final IProgressMonitor monitor) {
		final SubMonitor progress = SubMonitor.convert(monitor, Messages.ImportPlatformWizard_import_job_title, 100);
		final boolean autoBuild = ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding();
		boolean interrupted = false;
		IStatus result = Status.OK_STATUS;
		// Index and store the type system once, after the import and its builds have finished.
		final TypeSystemIndex typeSystemIndex = com.hybris.hyeclipse.commons.Activator.getDefault().getTypeSystemIndex();
		typeSystemIndex.beginBatch();
		try {
			setAutoBuild(false);
			checkCanceled(monitor);
			progress.subTask(Messages.ImportPlatformWizard_preparing);
			javaRuntime = AntJavaRuntime.getVMInstall();
			javaHome = AntJavaRuntime.getJavaHome(javaRuntime).getCanonicalFile();
			ProjectJavaRuntime.compilerCompliance(javaRuntime);
			progress.worked(5);
			// Do not remove existing projects if dependency preparation fails.
			final SubMonitor dependencyProgress = progress.split(30);
			final Collection<String> log;
			try {
				log = updateDependencies(dependencyProgress);
			} finally {
				dependencyProgress.done();
			}
			progress.subTask(Messages.ImportPlatformWizard_validating);
			if (!javaHome.equals(AntJavaRuntime.getJavaHome(javaRuntime).getCanonicalFile())) {
				throw new IOException("The selected JDK installation changed during Ant execution; retry the import");
			}
			this.systemConfig = SystemConfig.parse(log);
			this.systemConfig.validate();
			if (!data.platformDir().getCanonicalFile().equals(systemConfig.getPlatformHome())) {
				throw new IOException("Ant output belongs to a different platform");
			}
			this.systemConfig = systemConfig.withExtensionMetadata();
			progress.worked(5);
			checkCanceled(monitor);
			if (data.removeExistingProjects()) {
				final SubMonitor deletionProgress = progress.split(10);
				try {
					removeExistingProjects(deletionProgress);
				} finally {
					deletionProgress.done();
				}
			} else {
				progress.worked(10);
			}
			final SubMonitor importProgress = progress.split(45);
			try {
				importProjects(importProgress);
			} finally {
				importProgress.done();
			}
			checkCanceled(monitor);
			// Persist before restoring auto-build: builders must see the imported configuration.
			progress.subTask(Messages.ImportPlatformWizard_saving);
			saveSystemConfig();
			progress.worked(5);
		} catch (OperationCanceledException e) {
			result = Status.CANCEL_STATUS;
		} catch (InterruptedException e) {
			interrupted = true;
			result = Status.CANCEL_STATUS;
		} catch (CoreException | IOException | RuntimeException e) {
			Activator.logError(Messages.error_on_import, e);
			result = new Status(IStatus.ERROR, Activator.PLUGIN_ID, Messages.error_on_import, e);
		} finally {
			// Workspace operations can consume interruption; restore it after cleanup.
			final boolean cleanupInterrupted = Thread.interrupted();
			try {
				setAutoBuild(autoBuild);
			} catch (CoreException e) {
				Activator.logError(Messages.ImportPlatformWizard_autobuild_error + autoBuild, e);
				result = new MultiStatus(Activator.PLUGIN_ID, IStatus.ERROR, new IStatus[] { result },
						Messages.ImportPlatformWizard_autobuild_error + autoBuild, e);
			}
			final boolean waitInterrupted = autoBuild && awaitAutoBuild(monitor);
			typeSystemIndex.endBatch();
			progress.done();
			if (interrupted || cleanupInterrupted || waitInterrupted) {
				Thread.currentThread().interrupt();
			}
		}
		if (result.isOK()) {
			importCompleted();
		}
		return result;
	}

	/**
	 * Returns the parsed system configuration from the Ant dependency update task,
	 * or {@code null} if dependencies have not been updated yet.
	 *
	 * @return the parsed {@link SystemConfig}
	 */
	public SystemConfig getSystemConfig() {
		return systemConfig;
	}

	/** @throws CoreException if the successful import cannot be persisted */
	protected void saveSystemConfig() throws CoreException {
		com.hybris.hyeclipse.commons.Activator.getDefault().getSystemConfigRepository().save(systemConfig);
		com.hybris.hyeclipse.commons.Activator.getDefault().getTypeSystemIndex().requestRefresh();
	}

	/**
	 * @param monitor cancellation monitor
	 * @return Ant output used to populate the system configuration
	 * @throws IOException if Ant fails
	 * @throws InterruptedException if interrupted
	 */
	protected Collection<String> updateDependencies(final IProgressMonitor monitor)
			throws IOException, InterruptedException {
		return new ShellImporter(javaRuntime).executeAntTask(data.platformDir(), monitor);
	}

	/**
	 * @param monitor import progress monitor
	 * @throws CoreException if workspace import fails
	 * @throws InterruptedException if interrupted
	 */
	protected void importProjects(final IProgressMonitor monitor) throws CoreException, InterruptedException {
		new Importer(this.systemConfig, javaRuntime).resetProjectsFromLocalExtensions(data.platformDir(), monitor,
				data.fixClasspath(), data.removeHybrisBuilder(), data.createWorkingSet(), data.useMultiThread(),
				data.skipJarScanning());
	}

	/** Enables commands on the display thread and attaches sources to imported projects. */
	protected void importCompleted() {
		if (sourceArchive != null) {
			new ProjectSourceJob(sourceArchive).schedule();
		}
		Display.getDefault().asyncExec(() -> {
			if (!PlatformUI.isWorkbenchRunning()) {
				return;
			}
			final ISourceProviderService service = PlatformUI.getWorkbench().getService(ISourceProviderService.class);
			final CommandState state = (CommandState) service.getSourceProvider(CommandState.ID);
			if (state != null) {
				state.setEnabled();
			}
		});
	}

	/**
	 * Deletes existing Hybris extension projects from the workspace in parallel.
	 *
	 * @param monitor progress and cancellation monitor
	 * @throws CoreException if one or more project deletions fail
	 * @throws InterruptedException if interrupted while waiting for deletion tasks
	 */
	protected void removeExistingProjects(final IProgressMonitor monitor) throws CoreException, InterruptedException {
		monitor.subTask(Messages.ImportWizard_removing_extension);
		final IProject[] projects = ResourcesPlugin.getWorkspace().getRoot().getProjects();
		final List<IProject> projectsToDelete = new ArrayList<>();
		for (final IProject project : projects) {
			checkCanceled(monitor);
			if (FixProjectsUtils.isAHybrisExtension(project)) {
				projectsToDelete.add(project);
			}
		}
		monitor.beginTask(Messages.ImportWizard_removing_extension, projectsToDelete.size());
		if (projectsToDelete.isEmpty()) {
			return;
		}
		final ExecutorService executor = createDeleteExecutor(projectsToDelete.size());
		try {
			final CompletionService<Void> completionService = new ExecutorCompletionService<>(executor);
			// Forward cancellation without sharing the non-thread-safe monitor across worker threads.
			final IProgressMonitor deleteMonitor = new NullProgressMonitor() {
				@Override
				public boolean isCanceled() {
					return monitor.isCanceled();
				}
			};
			for (final IProject project : projectsToDelete) {
				completionService.submit(() -> {
					checkCanceled(monitor);
					project.delete(false, true, deleteMonitor);
					return null;
				});
			}
			awaitProjectDeletions(completionService, projectsToDelete.size(), monitor);
		} finally {
			shutdownExecutor(executor);
		}
	}

	private ExecutorService createDeleteExecutor(final int projectCount) {
		final int threadCount = Math.min(projectCount, Math.max(1, Runtime.getRuntime().availableProcessors()));
		final AtomicInteger threadNumber = new AtomicInteger(1);
		return Executors.newFixedThreadPool(threadCount, task -> {
			final Thread thread = new Thread(task, "hyeclipse-delete-project-" + threadNumber.getAndIncrement()); //$NON-NLS-1$
			thread.setDaemon(true);
			return thread;
		});
	}

	private void awaitProjectDeletions(final CompletionService<Void> completionService, final int totalTasks,
			final IProgressMonitor monitor) throws CoreException, InterruptedException {
		final List<IStatus> errors = new ArrayList<>();
		CoreException singleCoreException = null;
		int completed = 0;
		while (completed < totalTasks) {
			checkCanceled(monitor);
			final Future<Void> future = completionService.poll(POLL_INTERVAL_MILLIS, TimeUnit.MILLISECONDS);
			if (future == null) {
				continue;
			}
			completed++;
			try {
				future.get();
			} catch (ExecutionException e) {
				final Throwable cause = e.getCause();
				if (cause instanceof OperationCanceledException) {
					throw (OperationCanceledException) cause;
				}
				if (cause instanceof Error) {
					throw (Error) cause;
				}
				if (cause instanceof CoreException) {
					final CoreException coreException = (CoreException) cause;
					if (singleCoreException == null && errors.isEmpty()) {
						singleCoreException = coreException;
					} else {
						singleCoreException = null;
					}
					errors.add(coreException.getStatus());
				} else {
					singleCoreException = null;
					errors.add(new Status(IStatus.ERROR, Activator.PLUGIN_ID, Messages.error_on_import, cause));
				}
			}
			monitor.worked(1);
		}
		if (singleCoreException != null) {
			throw singleCoreException;
		}
		if (!errors.isEmpty()) {
			throw new CoreException(new MultiStatus(Activator.PLUGIN_ID, IStatus.ERROR,
					errors.toArray(new IStatus[0]), Messages.error_on_import, null));
		}
	}

	private void shutdownExecutor(final ExecutorService executor) {
		executor.shutdownNow();
		boolean interruptedDuringShutdown = false;
		try {
			if (!executor.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
				Activator.log("Timed out waiting for project deletion tasks to terminate."); //$NON-NLS-1$
			}
		} catch (InterruptedException e) {
			interruptedDuringShutdown = true;
		}
		if (interruptedDuringShutdown) {
			Thread.currentThread().interrupt();
		}
	}

	/** @return {@code true} if the wait was interrupted */
	private static boolean awaitAutoBuild(final IProgressMonitor monitor) {
		// Forward only cancellation so the wait does not replace the import's task name.
		final IProgressMonitor waitMonitor = new NullProgressMonitor() {
			@Override
			public boolean isCanceled() {
				return monitor.isCanceled();
			}
		};
		try {
			Job.getJobManager().join(ResourcesPlugin.FAMILY_AUTO_BUILD, waitMonitor);
		} catch (InterruptedException e) {
			return true;
		} catch (OperationCanceledException e) {
			// Canceled import: index what exists without waiting for the build.
		}
		return false;
	}

	private void setAutoBuild(final boolean enabled) throws CoreException {
		final IWorkspace workspace = ResourcesPlugin.getWorkspace();
		final IWorkspaceDescription description = workspace.getDescription();
		description.setAutoBuilding(enabled);
		workspace.setDescription(description);
	}

	private void checkCanceled(final IProgressMonitor monitor) {
		if (monitor.isCanceled()) {
			throw new OperationCanceledException();
		}
	}
}
