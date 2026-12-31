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
package com.hybris.hyeclipse.platform;

import static org.eclipse.core.runtime.IStatus.ERROR;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.IResourceDeltaVisitor;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.Status;
import org.eclipse.jdt.core.ElementChangedEvent;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.JavaCore;

/**
 * Tracks the {@code platform} Java project of the workspace.
 * <p>
 * Tracking runs between {@link #startTracking()} and {@link #stopTracking()},
 * which the bundle activator calls when the bundle starts and stops. State
 * changes are synchronized; the platform class path is computed outside the
 * lock so that workspace and Java model locks are never acquired while it is
 * held.
 */
public class PlatformHolder {
	
	private final ILog log = ILog.of(PlatformHolder.class);
	
	private final ClasspathChagedListener classpathChagedListener = new ClasspathChagedListener(this);
	private final WorkspaceChangedListener workspaceChangeListener = new WorkspaceChangedListener(this);
	
	private final Object lock = new Object();
	
	/** Guarded by {@link #lock}; volatile for lock-free reads. */
	private volatile boolean tracking;
	
	/** Guarded by {@link #lock}; volatile for lock-free reads. */
	private volatile Platform currentPlatform;
	
	PlatformHolder() {
		// tracking starts with the bundle
	}
	
	/**
	 * Registers the workspace and Java model listeners and detects an already
	 * existing platform project. Calling it while tracking has no effect.
	 * <p>
	 * Intended to be called by the bundle activator only.
	 */
	public void startTracking() {
		synchronized (lock) {
			if (tracking) {
				return;
			}
			tracking = true;
			final IWorkspace workspace = ResourcesPlugin.getWorkspace();
			workspace.addResourceChangeListener(workspaceChangeListener, IResourceChangeEvent.POST_CHANGE
					| IResourceChangeEvent.PRE_DELETE | IResourceChangeEvent.PRE_CLOSE);
			JavaCore.addElementChangedListener(classpathChagedListener, ElementChangedEvent.POST_CHANGE);
		}
		// Listeners are registered first, so a platform project added meanwhile is not missed.
		for (final IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
			projectAdded(project);
		}
	}
	
	/**
	 * Removes the listeners registered by {@link #startTracking()} and forgets the
	 * current platform. Calling it while not tracking has no effect.
	 * <p>
	 * Intended to be called by the bundle activator only.
	 */
	public void stopTracking() {
		synchronized (lock) {
			if (!tracking) {
				return;
			}
			tracking = false;
			ResourcesPlugin.getWorkspace().removeResourceChangeListener(workspaceChangeListener);
			JavaCore.removeElementChangedListener(classpathChagedListener);
			currentPlatform = null;
		}
	}

	/**
	 * @return the current platform, or {@code null} if no platform project is open
	 */
	public Platform getCurrent() {
		return currentPlatform;
	}
	
	/**
	 * @return {@code true} if an open platform project is tracked
	 */
	public boolean isPlatformAvailable() {
		return currentPlatform != null;
	}
	
	private Platform createPlatform(final IJavaProject platformJavaProject) {
		try {
			return new Platform(platformJavaProject);
		}
		catch (CoreException e) {
			log.log(new Status(ERROR, log.getBundle().getSymbolicName(), "Failed to update platform", e));
			return null;
		}
	}
	
	private void clear(final IProject project) {
		synchronized (lock) {
			final Platform platform = currentPlatform;
			if (platform != null && platform.getPlatformHome().equals(project)) {
				currentPlatform = null;
			}
		}
	}
	
	void classPathChanged() {
		final Platform platform = currentPlatform;
		if (platform == null) {
			return;
		}
		final Platform updated = createPlatform(platform.getPlatformJavaProject());
		if (updated == null) {
			return;
		}
		synchronized (lock) {
			// skip if the platform was closed or replaced while the class path was computed
			if (tracking && currentPlatform == platform) {
				currentPlatform = updated;
			}
		}
	}

	boolean isCurrentPlatformProject(IJavaProject javaProject) {
		final Platform platform = currentPlatform;
		return platform != null && platform.getPlatformJavaProject().equals(javaProject);
	}
	
	void projectAdded(final IProject project) {
		if (!tracking || !Platform.isPlatformProject(project)) {
			return;
		}
		final Platform current = currentPlatform;
		if (current != null) {
			logIfAnotherPlatform(current, project);
			return;
		}
		final Platform created = createPlatform(JavaCore.create(project));
		if (created == null) {
			return;
		}
		final Platform winner;
		synchronized (lock) {
			// the project may have been closed while the class path was computed
			if (!tracking || !Platform.isPlatformProject(project)) {
				return;
			}
			if (currentPlatform == null) {
				currentPlatform = created;
				return;
			}
			winner = currentPlatform;
		}
		logIfAnotherPlatform(winner, project);
	}
	
	private void logIfAnotherPlatform(final Platform current, final IProject project) {
		if (!current.getPlatformHome().equals(project)) {
			log.log(new Status(ERROR, log.getBundle().getSymbolicName(),
					"Platform project added while platform already available. There can only be ONE."));
		}
	}

	private void projectChanged(final IProject project) {
		final Platform platform = currentPlatform;
		if (platform != null && platform.getPlatformHome().equals(project)
				&& !Platform.isPlatformProject(project)) {
			clear(project);
		} else {
			// Import creates a project before opening it and assigning its Java nature.
			projectAdded(project);
		}
	}

	void workspaceChanged(IResourceChangeEvent event) {
		try {
			if (event.getType() == IResourceChangeEvent.PRE_DELETE || event.getType() == IResourceChangeEvent.PRE_CLOSE) {
				if (event.getResource() instanceof IProject) {
					clear((IProject) event.getResource());
				}
			}
			else if (event.getType() == IResourceChangeEvent.POST_CHANGE) {
				event.getDelta().accept(new IResourceDeltaVisitor() {

					@Override
					public boolean visit(IResourceDelta delta) throws CoreException {
						if (delta.getResource().getType() == IResource.PROJECT) {
							if (delta.getKind() == IResourceDelta.ADDED) {
								projectAdded((IProject) delta.getResource());
							} else if (delta.getKind() == IResourceDelta.CHANGED
									&& (delta.getFlags() & (IResourceDelta.DESCRIPTION | IResourceDelta.OPEN)) != 0) {
								projectChanged((IProject) delta.getResource());
							}
						}
						return delta.getResource().getType() == IResource.ROOT;
					}

				});
			}
		} catch (CoreException e) {
			log.log(new Status(ERROR, log.getBundle().getSymbolicName(), "Error when handling IResourceChangedEvent", e));
		}
	}

}
