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
package com.hybris.hyeclipse.tests;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.Description;
import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runner.RunWith;
import org.junit.runner.manipulation.Filter;
import org.junit.runners.BlockJUnit4ClassRunner;

import com.hybris.hyeclipse.junit.HybrisJUnitRequest;

import de.hybris.platform.testframework.HybrisJUnit4ClassRunner;

public class HybrisJUnitRequestTest {

	public static class PlainSample {
		@Test
		public void first() {
			// sample
		}

		@Test
		public void second() {
			// sample
		}
	}

	@RunWith(BlockJUnit4ClassRunner.class)
	public static class AnnotatedSample {
		@Test
		public void only() {
			// sample
		}
	}

	@Test
	public void usesCommerceRunnerFromTestClasspath() {
		final int before = HybrisJUnit4ClassRunner.created;
		final Result result = new JUnitCore().run(new HybrisJUnitRequest(PlainSample.class));
		Assert.assertEquals(2, result.getRunCount());
		Assert.assertEquals(before + 1, HybrisJUnit4ClassRunner.created);
	}

	@Test
	public void keepsDeclaredRunner() {
		final int before = HybrisJUnit4ClassRunner.created;
		final Result result = new JUnitCore().run(new HybrisJUnitRequest(AnnotatedSample.class));
		Assert.assertEquals(1, result.getRunCount());
		Assert.assertEquals(before, HybrisJUnit4ClassRunner.created);
	}

	@Test
	public void runsOnlyTheFilteredMethod() {
		final Filter filter = Filter.matchMethodDescription(Description.createTestDescription(PlainSample.class, "second"));
		final Result result = new JUnitCore().run(new HybrisJUnitRequest(PlainSample.class).filterWith(filter));
		Assert.assertEquals(1, result.getRunCount());
	}
}
