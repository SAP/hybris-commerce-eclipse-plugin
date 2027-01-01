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
package com.hybris.yps.hyeclipse.utils;

import java.lang.reflect.Method;

import org.junit.Assert;
import org.junit.Test;

public class ImporterBackofficeJarTest {

	private static boolean exported(final String path) throws Exception {
		final Method method = Importer.class.getDeclaredMethod("isExportedBackofficeJar", String.class);
		method.setAccessible(true);
		return ((Boolean) method.invoke(null, path)).booleanValue();
	}

	@Test
	public void exportsBackofficeFrameworkJars() throws Exception {
		Assert.assertTrue(exported("/backoffice/web/webroot/WEB-INF/lib/backoffice-core-2211.jar"));
		Assert.assertTrue(exported("/backoffice/web/webroot/WEB-INF/lib/zkbind-9.6.jar"));
		Assert.assertTrue(exported("/backoffice/web/webroot/WEB-INF/lib/cockpitframework-2211.jar"));
	}

	@Test
	public void keepsOtherJarsUnexported() throws Exception {
		Assert.assertFalse(exported("/backoffice/web/webroot/WEB-INF/lib/commons-lang3.jar"));
		Assert.assertFalse(exported("/backoffice/lib/backoffice-core-2211.jar"));
	}
}
