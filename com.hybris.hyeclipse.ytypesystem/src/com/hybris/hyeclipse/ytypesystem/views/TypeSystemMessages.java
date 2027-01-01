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
package com.hybris.hyeclipse.ytypesystem.views;

import org.eclipse.osgi.util.NLS;

/**
 * NLS messages for the Type System view.
 */
public final class TypeSystemMessages extends NLS {

	private static final String BUNDLE_NAME = "com.hybris.hyeclipse.ytypesystem.views.TypeSystemMessages"; //$NON-NLS-1$

	public static String TypeSystemView_filterPlaceholder;
	public static String TypeSystemView_refreshAction;
	public static String TypeSystemView_collapseAllAction;
	public static String TypeSystemView_openDefinitionAction;
	public static String TypeSystemView_openJavaClassAction;
	public static String TypeSystemView_locateJobTitle;
	public static String TypeSystemView_definitionNotFound;
	public static String TypeSystemView_platformUnavailable;
	public static String TypeSystemView_openEditorError;
	public static String TypeSystemView_javaSourceNotFound;
	public static String TypeSystemView_openJavaSourceError;

	static {
		NLS.initializeMessages(BUNDLE_NAME, TypeSystemMessages.class);
	}

	private TypeSystemMessages() {
		// intentionally empty
	}
}
