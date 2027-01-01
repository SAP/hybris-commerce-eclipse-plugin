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
package com.hybris.hyeclipse.tsv.handlers;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.ide.IDE;

import com.hybris.hyeclipse.platform.Platform;
import com.hybris.hyeclipse.tsv.Activator;
import com.hybris.hyeclipse.tsv.Messages;
import com.hybris.hyeclipse.tsv.editors.TSVEditor;
import com.hybris.hyeclipse.tsv.editors.TSVResultsInput;
import com.hybris.hyeclipse.tsv.editors.TSVResultsStorage;

/**
 * Runs the extended TSV analysis on extensions of the imported platform chosen by the user
 * and opens the results.
 */
public class TSVExtendedHandler extends AbstractHandler {

	@Override
	public Object execute(final ExecutionEvent event) throws ExecutionException {
		final IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindowChecked(event);
		final Shell shell = window.getShell();
		final TSVExtendedAnalyser analyser = new TSVExtendedAnalyser(shell);
		if (!analyser.loadExtensions()) {
			MessageDialog.openWarning(shell, Messages.TSVExtendedHandler_platformNotFoundTitle,
					Messages.TSVExtendedHandler_platformNotFoundMessage);
			return null;
		}
		final TSVExtendedDialog dialog = new TSVExtendedDialog(shell, analyser.getExtensions(),
				analyser.getDefaultSelection());
		if (dialog.open() != Window.OK) {
			return null;
		}
		final String report = analyser.runTSVAnalysis(dialog.getSelection());
		if (report != null) {
			try {
				IDE.openEditor(window.getActivePage(),
						new TSVResultsInput(new TSVResultsStorage(report, new Path("results"))), //$NON-NLS-1$
						TSVEditor.ID, true);
			} catch (PartInitException e) {
				Activator.logError(Messages.TSVExtendedHandler_openResultsError, e);
			}
		}
		return null;
	}

	@Override
	public boolean isEnabled() {
		return Platform.holder.isPlatformAvailable();
	}

}
