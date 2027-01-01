/*******************************************************************************
 * Copyright 2026 SAP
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
package com.hybris.hyeclipse.commons;

import java.io.File;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.osgi.service.prefs.BackingStoreException;

/**
 * Workspace preferences shared by the plugin bundles, including the configured SAP
 * Commerce platform location.
 */
public final class PlatformPreferences {

	/** Instance-scope preference node shared by the plugin bundles. */
	public static final String NODE = "com.hybris.hyeclipse.preferences";
	/** Key of the configured platform directory. */
	public static final String PLATFORM_HOME = "platform_home";

	private PlatformPreferences() {
	}

	/**
	 * @return the shared instance-scope preference node
	 */
	public static IEclipsePreferences node() {
		return InstanceScope.INSTANCE.getNode(NODE);
	}

	/**
	 * @return the configured platform directory, or {@code null} if none is configured
	 */
	public static String getPlatformHome() {
		return node().get(PLATFORM_HOME, null);
	}

	/**
	 * Stores and flushes the configured platform directory.
	 *
	 * @param platformHome platform directory
	 * @throws BackingStoreException if the preferences cannot be saved
	 */
	public static void setPlatformHome(final String platformHome) throws BackingStoreException {
		final IEclipsePreferences preferences = node();
		preferences.put(PLATFORM_HOME, platformHome);
		preferences.flush();
	}

	/**
	 * Finds the platform directory: the configured one, otherwise the location of the
	 * workspace project named {@value Constants#PLATFROM}.
	 *
	 * @return platform directory, or {@code null} if none is known
	 */
	public static File findPlatformHome() {
		final String configured = getPlatformHome();
		if (configured != null) {
			return new File(configured);
		}
		final IProject platformProject = ResourcesPlugin.getWorkspace().getRoot().getProject(Constants.PLATFROM);
		final IPath location = platformProject.getLocation();
		return location != null ? location.toFile() : null;
	}
}
