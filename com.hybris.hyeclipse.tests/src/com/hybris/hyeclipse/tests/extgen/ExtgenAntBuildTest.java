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
package com.hybris.hyeclipse.tests.extgen;

import java.io.File;
import java.io.IOException;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.debug.core.Launch;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import com.hybris.hyeclipse.extgen.utils.ExtensionUtils;

public class ExtgenAntBuildTest {

	private static final String SHELL = "/bin/sh";

	@Before
	public void requireShell() {
		Assume.assumeTrue(new File(SHELL).canExecute());
	}

	@Test(timeout = 10000)
	public void waitsUntilSuccessfulBuildHasTerminated() throws Exception {
		final ILaunch launch = launch("sleep 1; echo 'BUILD SUCCESSFUL'");
		ExtensionUtils.waitForAntBuild(launch, new NullProgressMonitor());
		Assert.assertTrue(launch.isTerminated());
	}

	@Test(timeout = 10000)
	public void failsOnNonzeroExitCode() throws Exception {
		final ILaunch launch = launch("sleep 1; exit 3");
		try {
			ExtensionUtils.waitForAntBuild(launch, new NullProgressMonitor());
			Assert.fail("expected the build to fail");
		} catch (CoreException e) {
			Assert.assertTrue(launch.isTerminated());
			Assert.assertTrue(e.getStatus().getMessage(), e.getStatus().getMessage().contains("3"));
		}
	}

	@Test(timeout = 10000)
	public void failsOnBuildFailedOutputDespiteZeroExitCode() throws Exception {
		final ILaunch launch = launch("sleep 1; echo 'BUILD FAILED' >&2; exit 0");
		try {
			ExtensionUtils.waitForAntBuild(launch, new NullProgressMonitor());
			Assert.fail("expected the build to fail");
		} catch (CoreException e) {
			Assert.assertTrue(launch.isTerminated());
		}
	}

	@Test(timeout = 10000)
	public void failsWithoutLaunch() {
		try {
			ExtensionUtils.waitForAntBuild(null, new NullProgressMonitor());
			Assert.fail("expected the build to fail");
		} catch (CoreException e) {
			Assert.assertNotNull(e.getStatus().getMessage());
		}
	}

	@Test(timeout = 10000)
	public void cancellationTerminatesTheBuild() throws Exception {
		final ILaunch launch = launch("sleep 30");
		final NullProgressMonitor monitor = new NullProgressMonitor();
		monitor.setCanceled(true);
		try {
			ExtensionUtils.waitForAntBuild(launch, monitor);
			Assert.fail("expected cancellation");
		} catch (OperationCanceledException e) {
			Assert.assertTrue(launch.isTerminated());
		}
	}

	private static ILaunch launch(final String script) throws IOException {
		final ILaunch launch = new Launch(null, ILaunchManager.RUN_MODE, null);
		final Process process = new ProcessBuilder(SHELL, "-c", script).start();
		DebugPlugin.newProcess(launch, process, "extgen-test");
		return launch;
	}
}
