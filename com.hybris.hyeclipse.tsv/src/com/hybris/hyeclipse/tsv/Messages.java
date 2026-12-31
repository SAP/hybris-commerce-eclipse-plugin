package com.hybris.hyeclipse.tsv;

import org.eclipse.osgi.util.NLS;

/**
 * User-visible messages of the TSV bundle.
 */
public class Messages extends NLS {
	private static final String BUNDLE_NAME = "com.hybris.hyeclipse.tsv.messages"; //$NON-NLS-1$
	public static String AddRemoveHybrisNatureHandler_error;
	public static String AddRemoveHybrisNatureHandler_job;
	public static String RunTSVWizard_error;
	public static String RunTSVWizard_taskCreating;
	public static String RunTSVWizard_taskOpening;
	public static String RunTSVWizard_TSVTitle;
	public static String RunTSVWizardPage_browse;
	public static String RunTSVWizardPage_browseTitle;
	public static String RunTSVWizardPage_description;
	public static String RunTSVWizardPage_directoryMissing;
	public static String RunTSVWizardPage_directoryNotFound;
	public static String RunTSVWizardPage_scanDirectory;
	public static String RunTSVWizardPage_title;
	public static String TsvBuilder_checking;
	public static String TsvBuilder_processing;
	public static String TSVEditor_nestedEditorError;
	public static String TSVEditor_resultsPage;
	public static String TSVExtendedDialog_message;
	public static String TSVExtendedDialog_run;
	public static String TSVExtendedDialog_title;
	public static String TSVExtendedHandler_openResultsError;
	public static String TSVExtendedHandler_platformNotFoundMessage;
	public static String TSVExtendedHandler_platformNotFoundTitle;
	public static String TSVPreferencePage_description;
	public static String TSVPreferencePage_high;
	public static String TSVPreferencePage_low;
	public static String TSVPreferencePage_medium;
	public static String TSVResultsInput_name;
	public static String TSVResultsInput_tooltip;
	static {
		// initialize resource bundle
		NLS.initializeMessages(BUNDLE_NAME, Messages.class);
	}

	private Messages() {
	}
}
