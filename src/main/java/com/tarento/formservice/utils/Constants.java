package com.tarento.formservice.utils;

import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang.WordUtils;
import org.apache.commons.lang3.StringUtils;

public interface Constants {

    public static final String LOGO_URL = "https://cabhound-static.s3.amazonaws.com/insuranceDoc/claim/tarento_logo.png";
    public static final int MAX_EXECUTOR_THREAD = 10;

    interface ServiceRepositories {
        static final String FORM_SERVICE = "formsService";
        static final String FORM_REPO = "formDao";
        static final String ELASTICSEARCH_REPO = "elasticSearchRepository";
    }

    interface RequestMethods {
        static final String GET = "GET";
        static final String POST = "POST";
        static final String OPTIONS = "OPTIONS";
        static final String DELETE = "DELETE";
        static final String PUT = "PUT";
    }

    interface ResponseCodes {
        static final int UNAUTHORIZED_ID = 401;
        static final int SUCCESS_ID = 200;
        static final int FAILURE_ID = 320;
        static final String UNAUTHORIZED = "Invalid credentials. Please try again.";
        static final String PROCESS_FAIL = "Process failed, Please try again.";
        static final String SUCCESS = "success";
    }

    interface Parameters {
        static final String ID = "id";
        static final String X_USER_INFO = "x-user-info";
        static final String X_USER_ID = "x-authenticated-userid";
        static final String USER_ID = "userId";
        static final String ORG_ID = "orgId";
        static final String EMAIL_ID = "emailId";
        static final String FIRST_NAME = "firstName";
        static final String LAST_NAME = "lastName";
        static final String SEARCH = "search";
        static final String RESPONSE_DATA = "responseData";
        static final String DATA_OBJECT = "dataObject";
        static final String INSPECTION = "inspection";
        static final String INSPECTOR_DATA_OBJECT = "inspectorDataObject";
        static final String COMMENTS = "comments";

        static final String ACTION = "action";
        static final String FIELD = "field";
        static final String CHANGED_FROM = "ChangedFrom";
        static final String CHANGED_TO = "ChangedTo";

        static final String AUTHORIZATION = "Authorization";
        static final String BEARER = "Bearer ";

        static final String UPDATED_BY = "updatedBy";
        static final String UPDATED_DATE = "updatedDate";
        static final String UPDATED_BY_EMAIL = "updatedByEmail";

        // filters
        static final String TO_CONSENT = "toConsent";
        static final String FORM_CONTEXT_LIST = "formContextList";
    }

    interface WorkflowActions {
        static final String SAVE_FORM_NOTES = "Save Form Notes";
        static final String ASSIGN_INSPECTOR = "Assign Inspector";
        static final String RETURN_APPLICATION = "Return Application";
        static final String COMPLETED_INSPECTION = "Complete Inspection";
        static final String APPROVE_APPLICATION = "Approve Application";
        static final String REJECT_APPLICATION = "Reject Application";
        static final String LEAD_INSPECTION_COMPLETED = "Lead inspection";
    }

    interface ResponseMessages {
        static final String ERROR_MESSAGE = "Unable to fetch the details. Please try again later!";
        static final String PACK_HASHCODE_EMPTY = "Hashcode cannot be empty! Please try again with valid hashcode";
        static final String PACK_DISTRIBUTION_INVALID = "This pack is no longer valid. Please contact admin!";
        static final String CHECK_REQUEST_PARAMS = "Check your request paramaters.";

        // form Validation
        static final String TITLE_MISSING = "Form title is missing";
        static final String FIELD_MISSING = "Form fields is missing";
        static final String FIELD_NAME_MISSING = "Field name is missing";
        static final String FIELD_ID_MISSING = "Field id is missing";
        static final String FIELD_ORDER_MISSING = "Check field order";
        static final String CLIENT_VERSION_MISSING = "Client version is missing";
        static final String FIELD_CONTEXT_TYPE_MISSING = "Field contextType is missing";
        static final String FIELD_TYPE_MISSING = "Field type is missing";
        static final String INVALID_FIELD_ORDER = "Invalid field order";
        static final String INVALID_CLIENT_VERSION = "Invalid client version";
        static final String SUBMISSION_STATUS_MISSING = "Submission status is missing";
        static final String INVALID_SUBMISSION_STATUS = "Invalid status. Allowed values: DRAFT, SUBMITTED.";
        static final String INVALID_USER_RESPONSE = "Invalid response at position: ";
        static final String QUESTION_TEXT_MISSING = "Question text missing at position: ";
        static final String ANSWER_MISSING_FOR_QUESTION = "Answer missing for question: ";
        static final String ANSWER_TYPE_MISSING_FOR_QUESTION = "Answer type missing for question: ";
        static final String USER_SUBMISSION_RESPONSE_MISSING = "User submission response is missing";
        static final String MANDATORY_FIELDS_MISSING = "Form Mandatory fields is missing";
        static final String QUESTION_ID_MISSING = "Question ID is missing at position: ";

        static final String FORM_ID_MISSING = "Form ID is missing";
        static final String USER_ID_MISSING = "User ID is Missing";
        static final String DATA_OBJECT_MISSING = "Data object is missing";
        static final String APPLICATION_ID_MISSING = "Application id is missing";
        static final String COMMENTS_MISSING = "Review comments is missing";
        static final String INSPECTOR_SUMMARY_MISSING = "Inspector Summary is missing";
        static final String SURVEY_REJECTED = "Rejected";
        static final String SURVEY_SUBMITTED = "Submitted";
        static final String FORM_RESPONSE_EMPTY = "Form response is empty";
        static final String INVALID_USER_ID = "Invalid userId";
        static final String CONTEXT_ID_MISSING = "Context ID is missing";
        static final String CONTEXT_NAME_MISSING = "Context name is missing";

        public static final String ADDITIONAL_PROPERTIES_MISSING = "Additional properties are required";
        public static final String BATCH_ID_MISSING = "BatchId is required";
        public static final String COURSE_ID_MISSING = "CourseId is required";
        public static final String ASSIGNMENT_URL_MISSING = "AssignmentUrl is required";
        static final String SUBMIT_URL_MISSING = "submitUrl is missing";

    }

    static final String HTTP = "https://";
    public static final String TIME_ZONE = "UTC";

    // constants
    public static final String NAME = "name";
    public static final String URL = "url";
    public static final String UP_SMF = "up-smf";
    public static final String _ID = "_id";
    public static final String ID = "id";
    public static final String FORM_ID = "formId";
    public static final String APPLICATION_ID = "applicationId";
    public static final String STATUS = "status";
    public static final String CREATED_BY = "createdBy";
    public static final String SUBMITTED_BY = "submittedBy";
    public static final String ASSIGNED_TO = "assignedTo";
    public static final String TIMESTAMP = "timestamp";
    public static final String EMPTY_SET = "emptySet";
    public static final String VALUE = "value";
    public static final String TYPE = "type";
    public static final String BY = "by";
    public static final String SURVEY_ID = "surveyId";
    public static final String LEAD_INSPECTOR = "inspectionLeadInspector";
    public static final String SURVEY_KAFKA_TOPIC = "nps_submission";
    public static final String SURVEY_UPGRADED_KAFKA_TOPIC = "nps_upgraded_submission";
    public static final String SURVEY_NPS_ACTIVITY = "nps_submission";
    public static final String FORM = "form";
    public static final String CONTEXT_TYPE = "contextType";
    public static final String PUBLISH = "PUBLISH";
    public static final String DRAFT = "DRAFT";
    public static final String DOC_TYPE = "_doc";
    public static final String TITLE = "title";
    public static final String META = "meta";
    public static final String MANDATORY_FIELDS = "mandatoryFields";
    public static final String CLIENT_VERSION = "clientVersion";
    public static final String CREATED_DATE = "createdDate";
    public static final String SUBMITTED_DATE = "submittedDate";
    public static final String UPDATED_DATE = "updatedDate";
    public static final String UPDATED_BY = "updatedBy";
    public static final String VERSION = "version";
    public static final String FIELDS = "fields";
    public static final String DOC_ID = "docId";
    public static final String COUNT = "count";
    public static final String DATA = "data";
    public static final String ORDER = "order";
    public static final String DESC = "DESC";
    public static final String RESPONSE = "response";
    public static final String MESSAGE = "message";
    public static final String USER = "user";
    public static final String ERROR = "error";
    public static final String SUBMITTED_CAPS = "SUBMITTED";
    public static final String DESC_CAPS = "DESC";
    public static final String CONTENT = "content";
    public static final String DOCUMENT_ID = "documentId";
    public static final String SAVED_STATUS = "savedStatus";
    public static final String RESPONSES_COUNT = "responsesCount";
    public static final String CREATED_FIELDS_COUNT = "createdFieldsCount";
    public static final String UPDATED_FIELDS_COUNT = "updatedFieldsCount";
    public static final String DELETED_FIELDS_COUNT = "deletedFieldsCount";
	public static final String FORM_OBJECT_ID = "formObjectId";
	public static final String TOTAL_FIELDS = "totalFields";
    public static final String ADDITIONAL_PROPERTIES = "additionalProperties";
    public static final String SUBMISSION_COUNT = "submissionCount";
    public static final String CONTEXT_ID = "contextId";
    public static final String CONTEXT_NAME = "contextName";
    public static final String FULL_NAME = "fullName";
    public static final String FIRST_NAME = "firstName";


    public static final String KEYSPACE_SUNBIRD = "sunbird";
    public static final String CORE_CONNECTIONS_PER_HOST_FOR_LOCAL = "coreConnectionsPerHostForLocal";
    public static final String CORE_CONNECTIONS_PER_HOST_FOR_REMOTE = "coreConnectionsPerHostForRemote";
    public static final String HEARTBEAT_INTERVAL = "heartbeatIntervalSeconds";
    public static final String CASSANDRA_CONFIG_HOST = "cassandra.config.host";
    public static final String SUNBIRD_CASSANDRA_CONSISTENCY_LEVEL = "sunbird_cassandra_consistency_level";
    public static final String DEFAULT_SUNBIRD_CASSANDRA_CONSISTENCY_LEVEL = "ONE";
    public static final String UPDATE = "UPDATE ";
    public static final String SET = " SET ";
    public static final String WHERE_ID = "where id";
    public static final String EQUAL_WITH_QUE_MARK = " = ? ";
    public static final String SEMICOLON = ";";
    public static final String UNKNOWN_IDENTIFIER = "Unknown identifier ";
    public static final String EXCEPTION_MSG_UPDATE = "Exception occurred while updating record to ";
    public static final String SUCCESS = "success";
    public static final String FAILED = "failed";
    public static final String ERROR_MESSAGE = "errmsg";
    public static final String EXCEPTION_MSG_FETCH = "Exception occurred while fetching record from ";
    public static final String INSERT_INTO = "INSERT INTO ";
    public static final String DOT = ".";
    public static final String OPEN_BRACE = "(";
    public static final String VALUES_WITH_BRACE = ") VALUES (";
    public static final String QUE_MARK = "?";
    public static final String COMMA = ",";
    public static final String CLOSING_BRACE = ");";
    public static final String USER_ORG_SERVICE_PREFIX = "UOS_";
    public static final String UNAUTHORIZED = "Unauthorized";
    public static final String API_VERSION_1 = "1.0";
    public static final String PROFILE_DETAILS = "profileDetails";
    public static final String EXCEPTION = "Exception in %s : %s";
    public static final String ASSIGNMENT = "assignment";
    public static final String BATCH_ID = "batchId";
    public static final String COURSE_ID = "courseId";
    public static final String ASSIGNMENT_URL = "assignmentUrl";
    public static final String EVALUATED = "EVALUATED";
    public static final String TOTAL_MARKS_GIVEN = "marksGiven";
    public static final String INSTRUCTOR_FEEDBACK = "instructorFeedback";
    public static final String INSTRUCTOR_ID = "instructorId";
    public static final String MAXIMUM_MARKS = "maximumMarks";
    public static final String SUBMITTED = "submitted";
    public static final String BULK_GET_APPLICATIONS_BY_ID = "api.bulkGetApplicationsById";
    public static final String API_VERSION_V2 = "2.0";
    public static final String QUESTION = "question";
    public static final String FIELD_TYPE = "fieldType";


    interface ServiceTypes {
        public static final String APPLICATION = "Application";
    }

    interface Operations {
        public static final String CREATE = "Created";
        public static final String UPDATE = "Updated";
        public static final String REMOVE = "Removed";
    }

    interface FormFieldTypes {
        public static final String TEXT = "text";
    }

    interface ElasticSearchFields {
        public static final Map<String, String> MAPPING = new HashMap<String, String>() {
            {
                put("formId", "formId");
                put("title", "title.keyword");
                put("applicationId", "_id");
                put("status", "status.keyword");
                put("createdBy", "createdBy.keyword");
                put("assignedTo", "inspection.assignedTo.id");
                put("inspectionStatus", "inspection.status.keyword");
                put("inspectionLeadInspector", "inspection.leadInspector");
                put("inspectionApplicationId", "inspection.applicationId.keyword");
                put("inspectionAssignedDate", "inspection.assignedDate");
                put("inspectionUpdatedDate", "inspection.updatedDate");
                put("updatedBy", "updatedBy.keyword");
            }
        };
    }

    public static String convertToTitleCase(String s) {
        if (StringUtils.isNotEmpty(s)) {
            char[] delimiters = {' ', '_'};
            String d = WordUtils.capitalizeFully(s, delimiters);
            return d;
        }
        return " ";
    }

}

