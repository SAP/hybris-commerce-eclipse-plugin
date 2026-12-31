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
package com.hybris.hyeclipse.tsv.preferences;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.eclipse.core.runtime.preferences.DefaultScope;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.jface.resource.StringConverter;
import org.eclipse.swt.graphics.RGB;

import com.hybris.hyeclipse.tsv.Activator;

/**
 * Initializes the default TSV preference values. It needs no display, so it can run on
 * any thread.
 */
public class PreferenceInitializer extends AbstractPreferenceInitializer {

	/** Default colour of high priority findings (red). */
	public static final RGB DEFAULT_HIGH_COLOR = new RGB(255, 0, 0);
	/** Default colour of medium priority findings (dark magenta). */
	public static final RGB DEFAULT_MEDIUM_COLOR = new RGB(128, 0, 128);
	/** Default colour of low priority findings (dark yellow). */
	public static final RGB DEFAULT_LOW_COLOR = new RGB(128, 128, 0);

	@Override
	public void initializeDefaultPreferences() {
		IEclipsePreferences defaults = DefaultScope.INSTANCE.getNode(Activator.PREFERENCE_QUALIFIER);
		defaults.put(PreferenceConstants.P_PRIORITY_HIGH_COLOR, StringConverter.asString(DEFAULT_HIGH_COLOR));
		defaults.put(PreferenceConstants.P_PRIORITY_MEDIUM_COLOR, StringConverter.asString(DEFAULT_MEDIUM_COLOR));
		defaults.put(PreferenceConstants.P_PRIORITY_LOW_COLOR, StringConverter.asString(DEFAULT_LOW_COLOR));
	}

}
