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
package com.hybris.yps.hyeclipse.extensionmods;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Path;
import org.junit.After;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.hybris.yps.hyeclipse.ExtensionHolder;

public class ExtensionModuleTrimmerTest {
	@Rule
	public final TemporaryFolder temporary = new TemporaryFolder();
	private final NullProgressMonitor monitor = new NullProgressMonitor();
	private IProject project;

	@After
	public void tearDown() throws Exception {
		if (project != null && project.exists()) {
			project.delete(false, true, monitor);
		}
	}

	@Test
	public void keepsFilesOfModulesThatAreNotDeclared() throws Exception {
		final File root = extension("<coremodule packageroot=\"com.example\"/>");
		final ExtensionHolder holder = holder(root, true, false);

		ExtensionModuleTrimmer.configureExtension(monitor, holder);

		Assert.assertTrue(new File(root, "web/src/Keep.java").isFile());
		Assert.assertTrue(new File(root, "src/Keep.java").isFile());
		Assert.assertFalse(read(root).contains("<!--"));
	}

	@Test
	public void removesDeclaredWebModuleOnRequest() throws Exception {
		final File root = extension("<coremodule packageroot=\"com.example\"/><webmodule webroot=\"/example\"/>");
		final ExtensionHolder holder = holder(root, true, false);

		ExtensionModuleTrimmer.configureExtension(monitor, holder);

		Assert.assertFalse(new File(root, "web").exists());
		Assert.assertTrue(new File(root, "src/Keep.java").isFile());
		final String descriptor = read(root);
		Assert.assertTrue(descriptor.contains("<!--<webmodule webroot=\"/example\"/>-->"));
		Assert.assertTrue(descriptor.contains("<coremodule"));
	}

	private File extension(final String modules) throws Exception {
		final File root = temporary.newFolder("ext" + UUID.randomUUID());
		Files.writeString(new File(root, "extensioninfo.xml").toPath(),
				"<extensioninfo><extension name=\"example\">" + modules + "</extension></extensioninfo>",
				StandardCharsets.UTF_8);
		for (final String dir : new String[] { "src", "web/src" }) {
			final File folder = new File(root, dir);
			Assert.assertTrue(folder.mkdirs());
			Files.writeString(new File(folder, "Keep.java").toPath(), "class Keep {}", StandardCharsets.UTF_8);
		}
		final String name = "trim" + UUID.randomUUID().toString().replace("-", "");
		project = ResourcesPlugin.getWorkspace().getRoot().getProject(name);
		final IProjectDescription description = ResourcesPlugin.getWorkspace().newProjectDescription(name);
		description.setLocation(new Path(root.getAbsolutePath()));
		project.create(description, monitor);
		project.open(monitor);
		return root;
	}

	private ExtensionHolder holder(final File root, final boolean core, final boolean web) {
		final ExtensionHolder holder = new ExtensionHolder(root.getAbsolutePath(), project.getName());
		holder.setCoreModule(core);
		holder.setWebModule(web);
		return holder;
	}

	private static String read(final File root) throws Exception {
		return Files.readString(new File(root, "extensioninfo.xml").toPath(), StandardCharsets.UTF_8);
	}
}
