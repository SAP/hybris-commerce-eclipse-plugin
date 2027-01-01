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
package de.hybris.platform.testframework;

import org.junit.runners.BlockJUnit4ClassRunner;
import org.junit.runners.model.InitializationError;

/**
 * Test stand-in for the Commerce runner, which is only available on a real platform classpath.
 */
public class HybrisJUnit4ClassRunner extends BlockJUnit4ClassRunner {

	/** Number of runners created, used to verify that the stand-in was selected. */
	public static int created;

	/**
	 * @param clazz test class
	 * @throws InitializationError if the class is not a valid JUnit 4 test
	 */
	public HybrisJUnit4ClassRunner(final Class<?> clazz) throws InitializationError {
		super(clazz);
		created++;
	}
}
