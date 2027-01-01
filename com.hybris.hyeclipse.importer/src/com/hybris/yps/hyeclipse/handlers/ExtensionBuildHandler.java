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
package com.hybris.yps.hyeclipse.handlers;

import java.lang.reflect.InvocationTargetException;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.osgi.util.NLS;
import org.eclipse.ui.handlers.HandlerUtil;

import com.hybris.yps.hyeclipse.utils.BuildUtils;
import com.hybris.yps.hyeclipse.utils.FixProjectsUtils;
import com.hybris.yps.hyeclipse.wizards.Messages;

/**
 * Handler for building the selected extension project.
 */
public class ExtensionBuildHandler extends AbstractHandler {
	protected static final String CFG_NAME = "yplatform_build"; //$NON-NLS-1$

	@Override
	public Object execute(final ExecutionEvent event) {
		final IProject project = getSelectedExtension(HandlerUtil.getCurrentSelection(event));
		if (project == null || !FixProjectsUtils.isAHybrisExtension(project)) {
			return null;
		}
		final String configName = getConfigName();
		new AbstractBuildJob(NLS.bind(getJobNamePattern(), project.getName())) {
			@Override
			protected void build(final IProgressMonitor monitor) throws InvocationTargetException {
				BuildUtils.refreshAndBuild(monitor, configName, project);
			}
		}.schedule();
		return null;
	}

	/**
	 * @return name prefix of the Ant launch configuration to run
	 */
	protected String getConfigName() {
		return CFG_NAME;
	}

	/**
	 * @return user-visible job name pattern; {@code {0}} is the project name
	 */
	protected String getJobNamePattern() {
		return Messages.BuildJob_buildExtension;
	}

	/**
	 * Returns the {@link IProject} project basing on the current selection
	 * 
	 * @param selection
	 *            current selection
	 * @return selected project or {@code null}
	 */
	private IProject getSelectedExtension(final ISelection selection) {
		if (!(selection instanceof IStructuredSelection)) {
			return null;
		}
		return Adapters.adapt(((IStructuredSelection) selection).getFirstElement(), IProject.class);
	}
}
