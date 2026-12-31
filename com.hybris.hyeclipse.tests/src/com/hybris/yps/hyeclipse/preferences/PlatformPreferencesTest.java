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
package com.hybris.yps.hyeclipse.preferences;

import java.io.File;

import org.eclipse.core.resources.ResourcesPlugin;
import org.junit.After;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import com.hybris.hyeclipse.commons.Constants;
import com.hybris.hyeclipse.commons.PlatformPreferences;

public class PlatformPreferencesTest {
	private String original;

	@Before
	public void setUp() {
		original = PlatformPreferences.getPlatformHome();
	}

	@After
	public void tearDown() throws Exception {
		if (original == null) {
			PlatformPreferences.node().remove(PlatformPreferences.PLATFORM_HOME);
			PlatformPreferences.node().flush();
		} else {
			PlatformPreferences.setPlatformHome(original);
		}
	}

	@Test
	public void returnsConfiguredPlatformHome() throws Exception {
		final File home = new File("/tmp/hybris/bin/platform");
		PlatformPreferences.setPlatformHome(home.getPath());

		Assert.assertEquals(home.getPath(), PlatformPreferences.getPlatformHome());
		Assert.assertEquals(home, PlatformPreferences.findPlatformHome());
	}

	@Test
	public void returnsNullWithoutPreferenceOrPlatformProject() {
		Assume.assumeFalse(ResourcesPlugin.getWorkspace().getRoot().getProject(Constants.PLATFROM).exists());
		PlatformPreferences.node().remove(PlatformPreferences.PLATFORM_HOME);

		Assert.assertNull(PlatformPreferences.findPlatformHome());
	}
}
