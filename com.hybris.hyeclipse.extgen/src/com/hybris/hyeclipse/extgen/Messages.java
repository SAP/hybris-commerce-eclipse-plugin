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
package com.hybris.hyeclipse.extgen;

import org.eclipse.osgi.util.NLS;

/**
 * Localized user-visible messages of the extgen bundle.
 */
public class Messages extends NLS {
	private static final String BUNDLE_NAME = "com.hybris.hyeclipse.extgen.messages"; //$NON-NLS-1$
	public static String ExtensionUtils_build_failed;
	public static String ExtensionUtils_exit_code;
	public static String ExtensionUtils_no_launch;
	public static String NewExtensionWizard_add_local_extensions_failed;
	public static String NewExtensionWizard_creating;
	public static String NewExtensionWizard_error_title;
	public static String NewExtensionWizard_importing;
	public static String NewExtensionWizard_invalid_location;
	public static String NewExtensionWizard_move_failed;
	public static String NewExtensionWizard_moving;
	public static String NewExtensionWizard_running_extgen;
	public static String NewExtensionWizardPage_auto_import;
	public static String NewExtensionWizardPage_core_module;
	public static String NewExtensionWizardPage_description;
	public static String NewExtensionWizardPage_location;
	public static String NewExtensionWizardPage_location_not_directory;
	public static String NewExtensionWizardPage_location_not_exists;
	public static String NewExtensionWizardPage_location_required;
	public static String NewExtensionWizardPage_name;
	public static String NewExtensionWizardPage_name_invalid;
	public static String NewExtensionWizardPage_name_required;
	public static String NewExtensionWizardPage_package;
	public static String NewExtensionWizardPage_package_invalid;
	public static String NewExtensionWizardPage_package_required;
	public static String NewExtensionWizardPage_template;
	public static String NewExtensionWizardPage_template_invalid;
	public static String NewExtensionWizardPage_title;
	public static String NewExtensionWizardPage_web_module;
	public static String NewExtensionWizardPage_working_set;
	static {
		// initialize resource bundle
		NLS.initializeMessages(BUNDLE_NAME, Messages.class);
	}

	private Messages() {
	}
}
