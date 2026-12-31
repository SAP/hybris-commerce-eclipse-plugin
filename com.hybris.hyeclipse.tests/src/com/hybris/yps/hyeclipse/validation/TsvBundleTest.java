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
package com.hybris.yps.hyeclipse.validation;

import org.eclipse.core.resources.IProjectNatureDescriptor;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IExtension;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.DefaultScope;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceConverter;
import org.junit.Assert;
import org.junit.Test;

import com.hybris.hyeclipse.tsv.Activator;
import com.hybris.hyeclipse.tsv.builder.HybrisNature;
import com.hybris.hyeclipse.tsv.builder.StandardTsvBuilder;
import com.hybris.hyeclipse.tsv.preferences.PreferenceConstants;
import com.hybris.hyeclipse.tsv.preferences.PreferenceInitializer;

/**
 * Checks the ids persisted by the TSV bundle and its preference defaults.
 */
public class TsvBundleTest {

	@Test
	public void persistedIdsAreStable() {
		Assert.assertEquals("com.hybris.hyeclipse.tsv.hybris", HybrisNature.NATURE_ID);
		Assert.assertEquals("com.hybris.hyeclipse.tsv.builder", StandardTsvBuilder.BUILDER_ID);
		final IProjectNatureDescriptor nature = ResourcesPlugin.getWorkspace().getNatureDescriptor(HybrisNature.NATURE_ID);
		Assert.assertNotNull(nature);
		Assert.assertNotNull(extension("org.eclipse.core.resources.builders", StandardTsvBuilder.BUILDER_ID));
		Assert.assertNotNull(extension("org.eclipse.core.resources.markers", "com.hybris.hyeclipse.tsv.tsvproblem"));
	}

	@Test
	public void initializesDefaultsOffTheUiThread() throws InterruptedException {
		final Throwable[] failure = new Throwable[1];
		final Thread thread = new Thread(() -> {
			try {
				new PreferenceInitializer().initializeDefaultPreferences();
			} catch (Throwable e) {
				failure[0] = e;
			}
		}, "tsv-preference-initializer");
		thread.start();
		thread.join(10000);
		Assert.assertNull(failure[0]);
		final IEclipsePreferences defaults = DefaultScope.INSTANCE.getNode(Activator.PREFERENCE_QUALIFIER);
		Assert.assertEquals("255,0,0", defaults.get(PreferenceConstants.P_PRIORITY_HIGH_COLOR, null));
		Assert.assertEquals("128,0,128", defaults.get(PreferenceConstants.P_PRIORITY_MEDIUM_COLOR, null));
		Assert.assertEquals("128,128,0", defaults.get(PreferenceConstants.P_PRIORITY_LOW_COLOR, null));
	}

	@Test
	public void preferenceStoreKeepsLegacyNodeAndHasDefaults() {
		Assert.assertEquals("com.hybris.hyeclipse.tsv.extended", Activator.PREFERENCE_QUALIFIER);
		final IPreferenceStore store = Activator.getDefault().getPreferenceStore();
		Assert.assertEquals(PreferenceInitializer.DEFAULT_HIGH_COLOR,
				PreferenceConverter.getColor(store, PreferenceConstants.P_PRIORITY_HIGH_COLOR));
		Assert.assertEquals(PreferenceInitializer.DEFAULT_LOW_COLOR,
				PreferenceConverter.getDefaultColor(store, PreferenceConstants.P_PRIORITY_LOW_COLOR));
	}

	private static IExtension extension(final String point, final String id) {
		return Platform.getExtensionRegistry().getExtension(point, id);
	}
}
