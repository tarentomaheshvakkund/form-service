package com.tarento.formservice.utils;

public interface PathRoutes {

	public interface FormServiceApi {
		final String FORMS_ROOT = "/forms";
		final String FORMS_ROOT_V2 = "/forms/v2";

		final String GET_ALL_FORMS = "/getAllForms";
		final String GET_FORM_BY_ID = "/getFormById";
		final String CREATE_FORM = "/createForm";
		final String UPDATE_FORM = "/updateForm";
		final String SEARCH = "/search";
		final String FORM_SUBMISSION_SEARCH = "/submissions/search";
		final String SAVE_FORM_SUBMIT = "/saveFormSubmit";
		final String SAVE_FORM_SUBMIT_V1 = "/v1/saveFormSubmit";
		final String SAVE_FORM_SUBMIT_BULK = "/saveFormSubmitBulk";
		final String GET_ALL_APPLICATIONS = "/getAllApplications";
		final String GET_APPLICATIONS_BY_ID = "/getApplicationsById";
		final String GET_APPLICATIONS_STATUS_COUNT = "/getApplicationsStatusCount";
		final String FILE_UPLOAD = "/fileUpload";
		final String DELETE_CLOUD_FILE = "/deleteCloudFile";
		final String REVIEW_APPLICATION = "/reviewApplication";
		final String ASSIGN = "/assign";
		final String SUBMIT_INSPECTION = "/submitInspection";
		final String RETURN_APPLICATION = "/returnApplication";
		final String APPROVE_APPLICATION = "/approveApplication";
		final String REJECT_APPLICATION = "/rejectApplication";
		final String ACTIVITY_LOGS = "/getActivityLogs";
		final String GPS_TAGGING = "/gpsTagging";
		final String CONSENT_APPLICATION = "/consentApplication";
		final String GET_ALL_FORM_STATUS = "/getAllFormStatus";
		final String GET_ALL_FORM_META_INFO= "/getAllFormsMetaInfo";
		final String SUBMIT_BULK_INSPECTION = "/submitBulkInspection";
		final String CONSENT_BULK_APPLICATION = "/consentBulkApplication";
		final String SAVE_PLAIN_FORM = "/v1/savePlainForm";
		final String GET_ALL_PLAIN_FORMS = "/getAllPlainForms";
		final String GET_PLAIN_FORM_BY_ID = "/getPlainFormById";
		final String TAG_FORM_TO_COURSE = "/tagFormToCourse";
		final String UNTAG_FORM_TO_COURSE = "/untagFormToCourse";
		final String SEARCH_FORMS = "/searchForms";
		final String GET_COURSE_LIST_FOR_SURVEY = "/getCourseListForSurveys";
        final String UPDATE_ASSIGNMENT_FEEDBACK = "/feedback";
        final String PREVIEW_ANSWER_ASSIGNMENT = "/submitDraft";
        final String SUBMIT_ANSWER_ASSIGNMENT = "/submit";
        final String BULK_GET_APPLICATIONS_BY_ID = "/bulkGetApplicationsById";
	}

	public interface JsonFormServiceApi {
		final String JSON_FORM_ROOT = "/admin";
		final String FORMS = "/forms";
		final String UPLOAD_JSON_DATA = "/uploadFormData";
	}
}
