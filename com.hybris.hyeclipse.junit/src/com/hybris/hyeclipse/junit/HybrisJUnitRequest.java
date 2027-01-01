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
package com.hybris.hyeclipse.junit;

import java.lang.reflect.InvocationTargetException;

import org.junit.runner.Request;
import org.junit.runner.RunWith;
import org.junit.runner.Runner;

/**
 * Request that runs a test class with the SAP Commerce test framework.
 * <p>
 * Classes that declare (or inherit) {@link RunWith} keep their runner, for example
 * Commerce integration tests extending {@code ServicelayerTest} or Mockito tests.
 * Other classes run with {@value #COMMERCE_RUNNER}, loaded from the test classpath
 * supplied by {@link HybrisJUnitClasspathProvider}, so the plugin itself does not ship
 * any Commerce binaries.
 */
public class HybrisJUnitRequest extends Request {

	/** Runner of the Commerce test framework, provided by the platform's coreserver. */
	public static final String COMMERCE_RUNNER = "de.hybris.platform.testframework.HybrisJUnit4ClassRunner";

	private final Class<?> clazz;

	/**
	 * @param clazz test class to run
	 */
	public HybrisJUnitRequest(final Class<?> clazz) {
		super();
		this.clazz = clazz;
	}

	@Override
	public Runner getRunner() {
		if (clazz.isAnnotationPresent(RunWith.class)) {
			return Request.aClass(clazz).getRunner();
		}
		try {
			final Class<?> runnerClass = Class.forName(COMMERCE_RUNNER, true, clazz.getClassLoader());
			return (Runner) runnerClass.getConstructor(Class.class).newInstance(clazz);
		} catch (final InvocationTargetException e) {
			throw new IllegalStateException("Could not initialize " + COMMERCE_RUNNER + " for " + clazz.getName(),
					e.getCause());
		} catch (final ReflectiveOperationException e) {
			throw new IllegalStateException(COMMERCE_RUNNER + " is not on the test classpath of " + clazz.getName(), e);
		}
	}

}
