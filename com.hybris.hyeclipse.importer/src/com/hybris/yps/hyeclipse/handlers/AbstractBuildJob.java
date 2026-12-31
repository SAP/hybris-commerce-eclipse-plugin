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

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.osgi.util.NLS;

import com.hybris.yps.hyeclipse.Activator;
import com.hybris.yps.hyeclipse.utils.BuildUtils;
import com.hybris.yps.hyeclipse.wizards.Messages;

/**
 * Base class for the user build jobs started by the build handlers.
 * <p>
 * The job disables the workspace auto-build while {@link #build(IProgressMonitor)}
 * runs and always restores it afterwards. Failures are returned as an error
 * {@link IStatus} so the job framework reports them, and cancellation results in
 * {@link Status#CANCEL_STATUS}.
 */
public abstract class AbstractBuildJob extends Job {

	/**
	 * Creates a user job.
	 *
	 * @param name user-visible job name
	 */
	protected AbstractBuildJob(final String name) {
		super(name);
		setUser(true);
	}

	@Override
	protected final IStatus run(final IProgressMonitor monitor) {
		final boolean autoBuilding = BuildUtils.isAutoBuilding();
		try {
			if (autoBuilding) {
				BuildUtils.setAutoBuilding(false);
			}
			build(monitor);
			return monitor.isCanceled() ? Status.CANCEL_STATUS : Status.OK_STATUS;
		} catch (OperationCanceledException e) {
			return Status.CANCEL_STATUS;
		} catch (InvocationTargetException e) {
			return error(e.getCause() != null ? e.getCause() : e);
		} catch (CoreException | RuntimeException e) {
			return error(e);
		} finally {
			if (autoBuilding) {
				BuildUtils.restoreAutoBuilding();
			}
			monitor.done();
		}
	}

	private IStatus error(final Throwable cause) {
		return new Status(IStatus.ERROR, Activator.PLUGIN_ID, NLS.bind(Messages.BuildJob_failed, getName()), cause);
	}

	/**
	 * Performs the build. Implementations should report progress on and check
	 * cancellation of the given monitor.
	 *
	 * @param monitor progress monitor of the job, never {@code null}
	 * @throws CoreException             if a workspace operation fails
	 * @throws InvocationTargetException if the build fails
	 * @throws OperationCanceledException if the build was cancelled
	 */
	protected abstract void build(IProgressMonitor monitor) throws CoreException, InvocationTargetException;
}
