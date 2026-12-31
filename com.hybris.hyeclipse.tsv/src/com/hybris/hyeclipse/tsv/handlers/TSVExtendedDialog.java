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

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CheckboxTableViewer;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

import com.hybris.hyeclipse.commons.config.ExtensionConfig;
import com.hybris.hyeclipse.tsv.Messages;

/**
 * Lets the user choose the extensions analysed by the extended TSV analysis.
 */
public class TSVExtendedDialog extends Dialog {

	private final List<ExtensionConfig> extensions;
	private final List<ExtensionConfig> selection;
	private CheckboxTableViewer viewer;

	/**
	 * @param parentShell parent shell
	 * @param extensions extensions to choose from
	 * @param initialSelection extensions checked when the dialog opens
	 */
	public TSVExtendedDialog(final Shell parentShell, final List<ExtensionConfig> extensions,
			final List<ExtensionConfig> initialSelection) {
		super(parentShell);
		this.extensions = extensions;
		this.selection = new ArrayList<>(initialSelection);
	}

	@Override
	protected void configureShell(final Shell shell) {
		super.configureShell(shell);
		shell.setText(Messages.TSVExtendedDialog_title);
	}

	@Override
	protected boolean isResizable() {
		return true;
	}

	@Override
	protected Control createDialogArea(final Composite parent) {
		final Composite area = (Composite) super.createDialogArea(parent);
		final Label label = new Label(area, SWT.WRAP);
		label.setText(Messages.TSVExtendedDialog_message);
		viewer = CheckboxTableViewer.newCheckList(area, SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		viewer.setLabelProvider(new LabelProvider() {
			@Override
			public String getText(final Object element) {
				return ((ExtensionConfig) element).getName();
			}
		});
		viewer.setInput(extensions);
		viewer.setCheckedElements(selection.toArray());
		GridDataFactory.fillDefaults().grab(true, true).hint(300, 400).applyTo(viewer.getControl());
		return area;
	}

	@Override
	protected void createButtonsForButtonBar(final Composite parent) {
		createButton(parent, IDialogConstants.OK_ID, Messages.TSVExtendedDialog_run, true);
		createButton(parent, IDialogConstants.CANCEL_ID, IDialogConstants.CANCEL_LABEL, false);
	}

	@Override
	protected void okPressed() {
		selection.clear();
		for (final Object element : viewer.getCheckedElements()) {
			selection.add((ExtensionConfig) element);
		}
		super.okPressed();
	}

	/**
	 * @return the extensions checked when the dialog was confirmed
	 */
	public List<ExtensionConfig> getSelection() {
		return selection;
	}
}
