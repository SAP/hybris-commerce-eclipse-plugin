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

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.osgi.util.NLS;

import com.hybris.yps.hyeclipse.wizards.Messages;

/**
 * Refreshes all open projects, then cleans and fully rebuilds the workspace.
 */
public class EclipseRefreshAndBuildHandler extends AbstractHandler {

	@Override
	public Object execute(final ExecutionEvent event) {
		new AbstractBuildJob(Messages.BuildJob_refreshWorkspace) {
			@Override
			protected void build(final IProgressMonitor monitor) throws CoreException {
				refreshAndFullBuild(monitor);
			}
		}.schedule();
		return null;
	}

	/**
	 * Refreshes all open projects and runs a clean followed by a full workspace
	 * build. The workspace build order already builds the platform project before
	 * the extensions that depend on it.
	 *
	 * @param monitor progress monitor
	 * @throws CoreException if refreshing or building fails
	 */
	private static void refreshAndFullBuild(final IProgressMonitor monitor) throws CoreException {
		final IWorkspace workspace = ResourcesPlugin.getWorkspace();
		final IProject[] projects = workspace.getRoot().getProjects();
		final SubMonitor progress = SubMonitor.convert(monitor, 100);
		final SubMonitor refresh = progress.split(20).setWorkRemaining(projects.length);
		for (final IProject project : projects) {
			if (project.isOpen()) {
				refresh.subTask(NLS.bind(Messages.BuildJob_refreshing, project.getName()));
				project.refreshLocal(IResource.DEPTH_INFINITE, refresh.split(1));
			} else {
				refresh.worked(1);
			}
		}
		progress.subTask(Messages.BuildJob_cleaning);
		workspace.build(IncrementalProjectBuilder.CLEAN_BUILD, progress.split(20));
		progress.subTask(Messages.BuildJob_building);
		workspace.build(IncrementalProjectBuilder.FULL_BUILD, progress.split(60));
	}
}
