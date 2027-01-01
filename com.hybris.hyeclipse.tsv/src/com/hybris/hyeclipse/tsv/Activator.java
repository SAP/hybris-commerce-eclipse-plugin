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
package com.hybris.hyeclipse.tsv;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.framework.BundleContext;

import com.hybris.hyeclipse.tsv.preferences.PreferenceInitializer;

/**
 * Activator of the type system validation (TSV) bundle.
 */
public class Activator extends AbstractUIPlugin {

	/** The plug-in ID. */
	public static final String PLUGIN_ID = "com.hybris.hyeclipse.tsv"; //$NON-NLS-1$

	/**
	 * Preference node of the TSV preferences. It is the symbolic name of the former
	 * {@code com.hybris.hyeclipse.tsv.extended} bundle, kept so that colours customised
	 * before the TSV bundles were merged are still found.
	 */
	public static final String PREFERENCE_QUALIFIER = "com.hybris.hyeclipse.tsv.extended"; //$NON-NLS-1$

	private static Activator plugin;

	private IPreferenceStore preferenceStore;

	@Override
	public void start(BundleContext context) throws Exception {
		super.start(context);
		plugin = this;
	}

	@Override
	public void stop(BundleContext context) throws Exception {
		plugin = null;
		super.stop(context);
	}

	/**
	 * Returns the shared instance.
	 *
	 * @return the shared instance, or {@code null} when the bundle is not active
	 */
	public static Activator getDefault() {
		return plugin;
	}

	/**
	 * Returns the TSV preference store, backed by the {@link #PREFERENCE_QUALIFIER} node.
	 * The defaults are set here because the preference initializer extension point only
	 * initialises the node named after the contributing bundle.
	 *
	 * @return the TSV preference store
	 */
	@Override
	public synchronized IPreferenceStore getPreferenceStore() {
		if (preferenceStore == null) {
			new PreferenceInitializer().initializeDefaultPreferences();
			preferenceStore = new ScopedPreferenceStore(InstanceScope.INSTANCE, PREFERENCE_QUALIFIER);
		}
		return preferenceStore;
	}

	/**
	 * Logs an error, or an informational message when no exception is given.
	 *
	 * @param msg the message
	 * @param e the cause, may be {@code null}
	 */
	public static void logError(String msg, Exception e) {
		getDefault().log(msg, e);
	}

	/**
	 * Logs an error, or an informational message when no exception is given.
	 *
	 * @param msg the message
	 * @param e the cause, may be {@code null}
	 */
	public void log(String msg, Exception e) {
		Status status = null;
		if (e != null) {
			status = new Status(IStatus.ERROR, PLUGIN_ID, IStatus.ERROR, msg, e);
		}
		else {
			status = new Status(IStatus.INFO, PLUGIN_ID, IStatus.OK, msg, e);
		}
		getLog().log(status);
	}

}
