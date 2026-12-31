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
package com.hybris.hyeclipse.tsv.handlers;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.swt.widgets.Shell;

import com.hybris.hyeclipse.commons.config.ExtensionConfig;
import com.hybris.hyeclipse.commons.config.SystemConfig;
import com.hybris.hyeclipse.commons.validation.ValidationService;
import com.hybris.hyeclipse.commons.validation.ValidationXml;
import com.hybris.hyeclipse.platform.Platform;
import com.hybris.hyeclipse.tsv.Activator;
import com.hybris.hyeclipse.tsv.Messages;

/**
 * Extended analysis of the imported type system, backed by the shared system configuration.
 */
public class TSVExtendedAnalyser {
	private final Shell shell;
	private final List<ExtensionConfig> extensions = new ArrayList<>();
	private final List<ExtensionConfig> defaultSelection = new ArrayList<>();
	private SystemConfig config;

	/**
	 * @param shell parent shell of the progress dialogs
	 */
	public TSVExtendedAnalyser(final Shell shell) {
		this.shell = shell;
	}

	/**
	 * Loads the extensions of the imported platform that have an items.xml file.
	 *
	 * @return {@code true} when the platform configuration was loaded
	 */
	public boolean loadExtensions() {
		if (!Platform.holder.isPlatformAvailable()) {
			return false;
		}
		try {
			new ProgressMonitorDialog(shell).run(true, true, monitor -> {
				monitor.beginTask(Messages.RunTSVWizard_taskCreating, IProgressMonitor.UNKNOWN);
				try {
					config = com.hybris.hyeclipse.commons.Activator.getDefault().getSystemConfigRepository()
							.find(Platform.holder.getCurrent().getPlatformHomeFile())
							.orElseThrow(() -> new IllegalStateException("Import the platform before running TSV"));
					for (final ExtensionConfig extension : config.getExtensionsInOrder()) {
						if (extension.getExtensionDirectory() == null || ValidationService.itemsFile(extension) == null) {
							continue;
						}
						extensions.add(extension);
						if (isSelectedByDefault(extension)) {
							defaultSelection.add(extension);
						}
					}
				} catch (CoreException | RuntimeException e) {
					throw new InvocationTargetException(e);
				} finally {
					monitor.done();
				}
			});
		} catch (InvocationTargetException e) {
			Activator.logError(Messages.RunTSVWizard_error, e);
			return false;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		}
		extensions.sort(Comparator.comparing(ExtensionConfig::getName));
		return true;
	}

	/** Custom extensions are analysed by default; template and platform extensions are not. */
	private boolean isSelectedByDefault(final ExtensionConfig extension) {
		final boolean template = extension.getName().startsWith("y")
				&& new File(extension.getExtensionDirectory(), "extgen.properties").isFile();
		final boolean platform = extension.isPlatformExtension() || extension.getExtensionDirectory()
				.toPath().startsWith(config.getBinDir().toPath().resolve("modules"));
		return !template && !platform;
	}

	/**
	 * @return the extensions that can be analysed, sorted by name
	 */
	public List<ExtensionConfig> getExtensions() {
		return extensions;
	}

	/**
	 * @return the extensions selected for analysis by default
	 */
	public List<ExtensionConfig> getDefaultSelection() {
		return defaultSelection;
	}

	/**
	 * Analyses the items.xml files of the given extensions.
	 *
	 * @param selected extensions to analyse
	 * @return the TSV report XML, or {@code null} when the analysis failed or was cancelled
	 */
	public String runTSVAnalysis(final Collection<ExtensionConfig> selected) {
		final List<File> files = new ArrayList<>();
		for (final ExtensionConfig extension : selected) {
			final File file = ValidationService.itemsFile(extension);
			if (file != null) {
				files.add(file);
			}
		}
		final String[] report = new String[1];
		try {
			new ProgressMonitorDialog(shell).run(true, true, monitor -> {
				try {
					monitor.beginTask(Messages.RunTSVWizard_taskCreating, IProgressMonitor.UNKNOWN);
					report[0] = ValidationXml.report(new ValidationService().analyze(config, files, monitor));
				} finally {
					monitor.done();
				}
			});
		} catch (InvocationTargetException e) {
			Activator.logError(Messages.RunTSVWizard_error, e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		return report[0];
	}
}
