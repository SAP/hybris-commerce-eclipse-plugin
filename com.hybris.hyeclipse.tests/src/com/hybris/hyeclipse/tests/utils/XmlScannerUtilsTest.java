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
package com.hybris.hyeclipse.tests.utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.xml.sax.SAXException;

import com.hybris.hyeclipse.commons.utils.XmlScannerUtils;

public class XmlScannerUtilsTest {

	private Path file;

	@Before
	public void createFile() throws IOException {
		file = Files.createTempFile("localextensions", ".xml"); //$NON-NLS-1$ //$NON-NLS-2$
	}

	@After
	public void deleteFile() throws IOException {
		Files.deleteIfExists(file);
	}

	@Test
	public void readsDeclaredExtensionNames() throws Exception {
		write("<hybrisconfig><extensions><extension name='Core'/><extension name='myext'/>" //$NON-NLS-1$
				+ "<extension dir='${HYBRIS_BIN_DIR}/custom/other'/></extensions></hybrisconfig>"); //$NON-NLS-1$
		Assert.assertEquals(new HashSet<String>(Arrays.asList("core", "myext")), //$NON-NLS-1$ //$NON-NLS-2$
				XmlScannerUtils.getLocalExtensions(file));
	}

	@Test(expected = SAXException.class)
	public void rejectsDoctypeDeclarations() throws Exception {
		write("<!DOCTYPE hybrisconfig [<!ENTITY x 'y'>]><hybrisconfig/>"); //$NON-NLS-1$
		XmlScannerUtils.getLocalExtensions(file);
	}

	private void write(final String content) throws IOException {
		Files.write(file, content.getBytes(StandardCharsets.UTF_8));
	}
}
