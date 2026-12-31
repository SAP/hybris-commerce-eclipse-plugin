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
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.IWorkspaceDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.hybris.yps.hyeclipse.Activator;

public class AbstractBuildJobTest {

	private boolean originalAutoBuild;

	@Before
	public void saveWorkspaceSettings() {
		originalAutoBuild = ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding();
	}

	@After
	public void restoreWorkspaceSettings() throws CoreException {
		setAutoBuild(originalAutoBuild);
	}

	@Test
	public void successDisablesAutoBuildWhileRunningAndRestoresIt() throws Exception {
		setAutoBuild(true);
		final AtomicBoolean autoBuildDuringBuild = new AtomicBoolean(true);
		final IStatus result = run(new AbstractBuildJob("success") { //$NON-NLS-1$
			@Override
			protected void build(final IProgressMonitor monitor) {
				autoBuildDuringBuild.set(ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding());
			}
		});
		Assert.assertTrue(result.isOK());
		Assert.assertFalse(autoBuildDuringBuild.get());
		Assert.assertTrue(ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding());
	}

	@Test
	public void successKeepsDisabledAutoBuild() throws Exception {
		setAutoBuild(false);
		final IStatus result = run(new AbstractBuildJob("disabled") { //$NON-NLS-1$
			@Override
			protected void build(final IProgressMonitor monitor) {
				// nothing to build
			}
		});
		Assert.assertTrue(result.isOK());
		Assert.assertFalse(ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding());
	}

	@Test
	public void coreExceptionReturnsErrorStatusAndRestoresAutoBuild() throws Exception {
		setAutoBuild(true);
		final CoreException failure = new CoreException(Status.error("build failed")); //$NON-NLS-1$
		final IStatus result = run(new AbstractBuildJob("failure") { //$NON-NLS-1$
			@Override
			protected void build(final IProgressMonitor monitor) throws CoreException {
				throw failure;
			}
		});
		Assert.assertEquals(IStatus.ERROR, result.getSeverity());
		Assert.assertEquals(Activator.PLUGIN_ID, result.getPlugin());
		Assert.assertSame(failure, result.getException());
		Assert.assertTrue(ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding());
	}

	@Test
	public void invocationTargetExceptionReportsItsCause() throws Exception {
		setAutoBuild(true);
		final IllegalStateException cause = new IllegalStateException("ant failed"); //$NON-NLS-1$
		final IStatus result = run(new AbstractBuildJob("ant") { //$NON-NLS-1$
			@Override
			protected void build(final IProgressMonitor monitor) throws InvocationTargetException {
				throw new InvocationTargetException(cause);
			}
		});
		Assert.assertEquals(IStatus.ERROR, result.getSeverity());
		Assert.assertSame(cause, result.getException());
		Assert.assertTrue(ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding());
	}

	@Test
	public void runtimeExceptionReturnsErrorStatusAndRestoresAutoBuild() throws Exception {
		setAutoBuild(true);
		final IStatus result = run(new AbstractBuildJob("runtime") { //$NON-NLS-1$
			@Override
			protected void build(final IProgressMonitor monitor) {
				throw new IllegalStateException("unexpected"); //$NON-NLS-1$
			}
		});
		Assert.assertEquals(IStatus.ERROR, result.getSeverity());
		Assert.assertTrue(ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding());
	}

	@Test
	public void cancellationReturnsCancelStatusAndRestoresAutoBuild() throws Exception {
		setAutoBuild(true);
		final IStatus result = run(new AbstractBuildJob("cancel") { //$NON-NLS-1$
			@Override
			protected void build(final IProgressMonitor monitor) {
				throw new OperationCanceledException();
			}
		});
		Assert.assertEquals(IStatus.CANCEL, result.getSeverity());
		Assert.assertTrue(ResourcesPlugin.getWorkspace().getDescription().isAutoBuilding());
	}

	@Test
	public void jobIsUserJob() {
		final AbstractBuildJob job = new AbstractBuildJob("user") { //$NON-NLS-1$
			@Override
			protected void build(final IProgressMonitor monitor) {
				// nothing to build
			}
		};
		Assert.assertTrue(job.isUser());
	}

	private static IStatus run(final AbstractBuildJob job) throws InterruptedException {
		job.setUser(false);
		job.schedule();
		job.join();
		return job.getResult();
	}

	private static void setAutoBuild(final boolean enabled) throws CoreException {
		final IWorkspace workspace = ResourcesPlugin.getWorkspace();
		final IWorkspaceDescription description = workspace.getDescription();
		description.setAutoBuilding(enabled);
		workspace.setDescription(description);
	}
}
