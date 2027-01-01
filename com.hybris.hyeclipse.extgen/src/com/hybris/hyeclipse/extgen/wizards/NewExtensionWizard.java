/*******************************************************************************
 * Copyright 2020 SAP
 * 
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License.  You may obtain a copy
 * of the License at
 * 
 *   http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.  See the
 * License for the specific language governing permissions and limitations under
 * the License.
 ******************************************************************************/
package com.hybris.hyeclipse.extgen.wizards;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.operation.IRunnableWithProgress;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.wizard.Wizard;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.INewWizard;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkingSet;
import org.eclipse.ui.IWorkingSetManager;
import org.eclipse.ui.PlatformUI;
import org.xml.sax.SAXException;

import com.hybris.hyeclipse.extgen.Activator;
import com.hybris.hyeclipse.extgen.Messages;
import com.hybris.hyeclipse.extgen.utils.ExtensionUtils;
import com.hybris.hyeclipse.extgen.utils.PathUtils;
import com.hybris.yps.hyeclipse.ExtensionHolder;

/**
 * Wizard generating a new extension with the platform extgen Ant target and
 * optionally importing it into the workspace.
 */
public class NewExtensionWizard extends Wizard implements INewWizard {

	private NewExtensionWizardPage wizardPage;
	private ISelection currentSelection;
	private boolean autoImport;
	private ExtensionHolder extension;
	private File saveLocation;
	private String templateName;
	private String packageName;
	private String workingSet;

	/**
	 * Creates the wizard.
	 */
	public NewExtensionWizard() {
		super();
		setNeedsProgressMonitor(true);
	}

	@Override
	public void addPages() {
		wizardPage = new NewExtensionWizardPage(currentSelection);
		addPage(wizardPage);
	}

	@Override
	public void init(IWorkbench workbench, IStructuredSelection selection) {
		this.currentSelection = selection;
	}

	@Override
	public boolean performFinish() {
		getWizardPageConfig();
		IRunnableWithProgress runnable = new IRunnableWithProgress() {
			@Override
			public void run(IProgressMonitor monitor) throws InvocationTargetException {
				try {
					generateExtension(monitor, extension.getName(), saveLocation);
				} catch (CoreException | IOException e) {
					throw new InvocationTargetException(e);
				}
			}
		};
		try {
			getContainer().run(true, true, runnable);
		} catch (InterruptedException ie) {
			// cancelled by the user; keep the wizard open
			return false;
		} catch (InvocationTargetException ite) {
			Throwable realException = ite.getTargetException();
			Activator.logError("Failed to generate extension " + extension.getName(), ite); //$NON-NLS-1$
			String message = realException.getMessage() != null ? realException.getMessage()
					: realException.toString();
			MessageDialog.openError(getShell(), Messages.NewExtensionWizard_error_title, message);
			return false;
		}
		return true;
	}

	/**
	 * Loads {@link WizardPage} GUI configuration
	 **/
	private void getWizardPageConfig() {
		this.autoImport = wizardPage.getAutoImportCheckboxSelection();
		this.packageName = wizardPage.getPackageName();
		this.templateName = wizardPage.getTemplateName();
		this.saveLocation = wizardPage.getExtensionDirectory();
		String path = PathUtils.getCustomExtensionPath(saveLocation, wizardPage.getExtensionName());
		this.extension = new ExtensionHolder(path, wizardPage.getExtensionName());
		this.extension.setCoreModule(wizardPage.getCoreModuleCheckboxSelection());
		this.extension.setWebModule(wizardPage.getWebModuleCheckboxSelection());
		this.workingSet = wizardPage.getWorkingSet();
		wizardPage.setDefaultExtensionLocation(saveLocation.getAbsolutePath());
	}

	/**
	 * Generates, moves and optionally imports the extension. Runs outside the
	 * display thread; only the working set update is executed on it.
	 * 
	 * @param monitor
	 *            progress monitor
	 * @param extensionName
	 *            name of the extension
	 * @param folder
	 *            extension save directory
	 */
	private void generateExtension(IProgressMonitor monitor, String extensionName, File folder)
			throws CoreException, IOException {
		SubMonitor progress = SubMonitor.convert(monitor, NLS.bind(Messages.NewExtensionWizard_creating, extensionName),
				10);
		if (!folder.exists() || !folder.isDirectory()) {
			throw new CoreException(new Status(IStatus.ERROR, Activator.PLUGIN_ID,
					NLS.bind(Messages.NewExtensionWizard_invalid_location, folder)));
		}
		progress.subTask(NLS.bind(Messages.NewExtensionWizard_running_extgen, extensionName));
		ExtensionUtils.runExtgen(progress.split(5), extensionName, packageName, templateName);
		// checks if the extension should be moved from the directory in which it was generated
		if (!PathUtils.getDefaultExtensionDirPath().equals(folder.getAbsolutePath())) {
			progress.subTask(NLS.bind(Messages.NewExtensionWizard_moving, folder));
			moveExtension();
		}
		progress.setWorkRemaining(4);
		if (autoImport) {
			progress.subTask(NLS.bind(Messages.NewExtensionWizard_importing, extensionName));
			ExtensionUtils.importExtension(progress.split(1), saveLocation, extensionName);
			addToLocalExtensions();
			ExtensionUtils.configureModules(progress.split(2), extension);
			Display.getDefault().syncExec(this::addExtensionToWorkingSet);
		}
	}

	/**
	 * Moves extension to given directory
	 */
	private void moveExtension() throws IOException {
		try {
			ExtensionUtils.moveExtension(saveLocation, extension.getName());
		} catch (IOException e) {
			throw new IOException(NLS.bind(Messages.NewExtensionWizard_move_failed, saveLocation.getAbsolutePath()),
					e);
		}
	}

	/**
	 * Adds extension to localextensions.xml
	 */
	private void addToLocalExtensions() throws IOException {
		try {
			ExtensionUtils.addToLocalExtension(saveLocation, workingSet, extension.getName());
		} catch (SAXException | ParserConfigurationException | TransformerException e) {
			throw new IOException(NLS.bind(Messages.NewExtensionWizard_add_local_extensions_failed,
					extension.getName()), e);
		}
	}

	/**
	 * Adds the imported extension project to the selected working set. Must run
	 * on the display thread.
	 */
	private void addExtensionToWorkingSet() {
		if (workingSet == null || workingSet.isEmpty()) {
			return;
		}
		IProject proj = ResourcesPlugin.getWorkspace().getRoot().getProject(extension.getName());
		IWorkingSetManager manager = PlatformUI.getWorkbench().getWorkingSetManager();
		IWorkingSet ws = manager.getWorkingSet(workingSet);
		if (ws == null) {
			manager.addWorkingSet(manager.createWorkingSet(workingSet, new IAdaptable[] { proj }));
		} else {
			Set<IAdaptable> projs = new HashSet<>(Arrays.asList(ws.getElements()));
			projs.add(proj);
			ws.setElements(projs.toArray(new IAdaptable[projs.size()]));
		}
	}

	/**
	 * Sets the selection the wizard was opened with.
	 * 
	 * @param currentSelection
	 *            current workbench selection
	 */
	public void setCurrentSelection(ISelection currentSelection) {
		this.currentSelection = currentSelection;
	}
}
