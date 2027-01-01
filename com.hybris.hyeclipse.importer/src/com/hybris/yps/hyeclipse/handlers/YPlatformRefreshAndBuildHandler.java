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
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IProgressMonitor;

import com.hybris.hyeclipse.commons.Constants;
import com.hybris.yps.hyeclipse.utils.BuildUtils;
import com.hybris.yps.hyeclipse.wizards.Messages;

/**
 * Runs the platform Ant build ({@code ant all}) and refreshes the workspace.
 */
public class YPlatformRefreshAndBuildHandler extends AbstractHandler {

	@Override
	public Object execute(final ExecutionEvent event) {
		final IProject platform = ResourcesPlugin.getWorkspace().getRoot().getProject(Constants.PLATFROM);
		final String configName = getConfigName();
		new AbstractBuildJob(getJobName()) {
			@Override
			protected void build(final IProgressMonitor monitor) throws InvocationTargetException {
				BuildUtils.refreshAndBuild(monitor, configName, platform);
			}
		}.schedule();
		return null;
	}

	/**
	 * @return name of the Ant launch configuration to run
	 */
	protected String getConfigName() {
		return "yplatform_build"; //$NON-NLS-1$
	}

	/**
	 * @return user-visible job name
	 */
	protected String getJobName() {
		return Messages.BuildJob_buildPlatform;
	}
}
