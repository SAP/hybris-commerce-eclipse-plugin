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
package com.hybris.hyeclipse.commons.typesystem;

import java.io.IOException;

import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchesListener2;

import com.hybris.hyeclipse.commons.Activator;
import com.hybris.hyeclipse.commons.Constants;

/** Lifecycle owner for non-blocking IDE lookups and coalesced post-build indexing. */
public final class TypeSystemIndex implements IResourceChangeListener, ILaunchesListener2 {
	private static final long REFRESH_DELAY_MILLIS = 300;
	private static final String ANT_LAUNCH_CONFIGURATION_TYPE = "org.eclipse.ant.AntLaunchConfigurationType"; //$NON-NLS-1$
	private final IWorkspace workspace;
	private final TypeSystemRepository repository;
	private final Job refreshJob;
	private boolean active;
	private int batchDepth;
	private boolean refreshPending;
	private String initializedHome;

	/**
	 * @param workspace owning workspace
	 * @param repository persistent snapshot store
	 */
	public TypeSystemIndex(final IWorkspace workspace, final TypeSystemRepository repository) {
		this.workspace = workspace;
		this.repository = repository;
		refreshJob = new Job(TypeSystemMessages.index_job_title) {
			@Override
			protected IStatus run(final IProgressMonitor monitor) {
				return update(monitor);
			}
		};
		refreshJob.setSystem(true);
		refreshJob.setRule(workspace.getRoot());
	}

	/** Registers the listener and restores or creates the initial snapshot in a background Job. */
	public synchronized void start() {
		if (!active) {
			active = true;
			workspace.addResourceChangeListener(this, IResourceChangeEvent.POST_BUILD);
			if (DebugPlugin.getDefault() != null) {
				DebugPlugin.getDefault().getLaunchManager().addLaunchListener(this);
			}
			refreshJob.schedule();
		}
	}

	/** Unregisters the workspace listener and cancels pending work. */
	public synchronized void stop() {
		active = false;
		workspace.removeResourceChangeListener(this);
		if (DebugPlugin.getDefault() != null) {
			DebugPlugin.getDefault().getLaunchManager().removeLaunchListener(this);
		}
		refreshJob.cancel();
	}

	/**
	 * @return latest known snapshot, restoring the persisted snapshot on its first lookup without
	 *         parsing generated sources or waiting for a background scan
	 */
	public TypeSystemSnapshot getSnapshot() {
		final IProject platform = platform();
		if (!platform.isOpen() || platform.getLocation() == null) {
			return TypeSystemSnapshot.empty();
		}
		final String home = platform.getLocation().toOSString();
		restoreSnapshotIfNeeded(platform, home);
		return repository.peek(platform.getLocation().toFile());
	}

	/**
	 * Waits for pending indexing from a background operation, never from the UI thread.
	 * @param monitor cancellation monitor
	 * @throws InterruptedException if the operation is interrupted
	 */
	public void awaitPendingRefresh(final IProgressMonitor monitor) throws InterruptedException {
		refreshJob.join(0, monitor);
	}

	/**
	 * Schedules a complete replacement scan after import or a build. While a batch is open the request is only
	 * remembered and {@link #endBatch()} schedules a single scan.
	 */
	public synchronized void requestRefresh() {
		if (!active) {
			return;
		}
		if (batchDepth > 0) {
			refreshPending = true;
		} else {
			refreshJob.schedule(REFRESH_DELAY_MILLIS);
		}
	}

	/**
	 * Suspends automatic refreshes until the matching {@link #endBatch()}, so a long operation such as an import
	 * is indexed and stored once. Calls may be nested.
	 */
	public synchronized void beginBatch() {
		batchDepth++;
	}

	/** Closes a {@link #beginBatch()} and schedules one scan if a refresh was requested meanwhile. */
	public synchronized void endBatch() {
		if (batchDepth > 0 && --batchDepth == 0 && refreshPending) {
			refreshPending = false;
			requestRefresh();
		}
	}

	/** Starts the index if it is not active, otherwise schedules an immediate complete scan, even during a batch. */
	public synchronized void reindex() {
		refreshPending = false;
		if (active) {
			refreshJob.schedule();
		} else {
			start();
		}
	}

	@Override
	public void resourceChanged(final IResourceChangeEvent event) {
		if (event.getType() == IResourceChangeEvent.POST_BUILD) {
			requestRefresh();
		}
	}

	@Override
	public void launchesRemoved(final ILaunch[] launches) {
		// unused
	}

	@Override
	public void launchesAdded(final ILaunch[] launches) {
		// unused
	}

	@Override
	public void launchesChanged(final ILaunch[] launches) {
		// unused
	}

	@Override
	public void launchesTerminated(final ILaunch[] launches) {
		for (final ILaunch launch : launches) {
			if (isAntLaunch(launch)) {
				requestRefresh();
				return;
			}
		}
	}

	private static boolean isAntLaunch(final ILaunch launch) {
		if (launch == null) {
			return false;
		}
		final ILaunchConfiguration config = launch.getLaunchConfiguration();
		if (config == null) {
			return false;
		}
		try {
			return config.getType() != null
					&& ANT_LAUNCH_CONFIGURATION_TYPE.equals(config.getType().getIdentifier());
		} catch (CoreException e) {
			return false;
		}
	}

	private IProject platform() {
		return workspace.getRoot().getProject(Constants.PLATFROM);
	}

	private void restoreSnapshotIfNeeded(final IProject platform, final String home) {
		synchronized (this) {
			if (home.equals(initializedHome)) {
				return;
			}
			try {
				repository.load(platform.getLocation().toFile());
			} catch (IOException e) {
				Activator.logError("Could not restore type index; rebuilding from generated sources", e);
			}
			initializedHome = home;
		}
	}

	private IStatus update(final IProgressMonitor monitor) {
		synchronized (this) {
			if (!active) {
				return Status.CANCEL_STATUS;
			}
		}
		final IProject platform = platform();
		if (!platform.isOpen() || platform.getLocation() == null) {
			return Status.OK_STATUS;
		}
		try {
			final String home = platform.getLocation().toOSString();
			// Restore saved types before scanning so consumers can use them during the refresh.
			restoreSnapshotIfNeeded(platform, home);
			final IFolder generated =
					platform.getFolder(TypeSystemConstants.GENERATED_SOURCE_DIRECTORY);
			if (!generated.exists() && (generated.getLocation() == null
					|| !generated.getLocation().toFile().isDirectory())) {
				return Status.OK_STATUS;
			}
			final TypeSystemSnapshot snapshot = new GeneratedModelScanner().scan(platform, monitor);
			if (monitor.isCanceled()) {
				return Status.CANCEL_STATUS;
			}
			synchronized (this) {
				if (!active) {
					return Status.CANCEL_STATUS;
				}
				repository.save(platform.getLocation().toFile(), snapshot);
				initializedHome = home;
			}
			return Status.OK_STATUS;
		} catch (OperationCanceledException e) {
			return Status.CANCEL_STATUS;
		} catch (CoreException | IOException | RuntimeException e) {
			Activator.logError("Could not refresh generated type index; retaining the previous snapshot", e);
			return new Status(IStatus.ERROR, Activator.PLUGIN_ID, TypeSystemMessages.index_error, e);
		} finally {
			monitor.done();
		}
	}
}
