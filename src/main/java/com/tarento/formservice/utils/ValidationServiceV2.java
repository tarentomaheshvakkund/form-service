package com.tarento.formservice.utils;

import com.tarento.formservice.modelsv2.*;
import com.tarento.formservice.service.UtilityService;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.util.*;

@Service
public class ValidationServiceV2 {

    public static final Logger LOGGER = LoggerFactory.getLogger(ValidationServiceV2.class);

    @Autowired
    AppConfiguration appConfig;

    @Autowired
    private UtilityService utilityService;

    public enum Status {
        DRAFT,
        SUBMITTED,
        PUBLISH,
        UNPUBLISH
    }

    public String validateCreateForm(FormRequest form, String userId, String requestContextType) throws IOException {

        if (StringUtils.isNotBlank(requestContextType) && appConfig.getAllowedformContextTypeList().contains(requestContextType) && requestContextType.equals(Constants.ASSIGNMENT)) {
            return validateCreateAssignment(form, userId);
        }

        Map<String, Object> userData = utilityService.getUsersReadData(userId);
        if (MapUtils.isEmpty(userData)) {
            return Constants.ResponseMessages.INVALID_USER_ID;
        }
        if (form == null) {
            return Constants.ResponseMessages.CHECK_REQUEST_PARAMS;
        }
        if (StringUtils.isBlank(form.getTitle())) {
            return Constants.ResponseMessages.TITLE_MISSING;
        }
        if (form.getFields() == null || form.getFields().isEmpty()) {
            return Constants.ResponseMessages.FIELD_MISSING;
        }
        if (form.getClientVersion() == null) {
            return Constants.ResponseMessages.CLIENT_VERSION_MISSING;
        } else if (form.getClientVersion() <= 0.0f) {
            return Constants.ResponseMessages.INVALID_CLIENT_VERSION;
        }
        List<Integer> fieldOrders = new ArrayList<>();
        for (FieldMeta field : form.getFields()) {
            if (StringUtils.isBlank(field.getFieldType())) {
                return Constants.ResponseMessages.FIELD_TYPE_MISSING;
            }
            if (StringUtils.isBlank(field.getName())) {
                return Constants.ResponseMessages.FIELD_NAME_MISSING;
            }
            if (field.getOrder() == null) {
                return Constants.ResponseMessages.FIELD_ORDER_MISSING;
            } else if (field.getOrder() <= 0 || fieldOrders.contains(field.getOrder())) {
                return Constants.ResponseMessages.INVALID_FIELD_ORDER;
            }
            fieldOrders.add(field.getOrder());
        }
        return Constants.ResponseCodes.SUCCESS;
    }

    public String validateUpdateForm(FormRequest form, String userId) throws IOException {

        Map<String, Object> userData = utilityService.getUsersReadData(userId);
        if (MapUtils.isEmpty(userData)) {
            return Constants.ResponseMessages.INVALID_USER_ID;
        }
        if (form == null) {
            return Constants.ResponseMessages.CHECK_REQUEST_PARAMS;
        }
        if (StringUtils.isBlank(form.getTitle())) {
            return Constants.ResponseMessages.TITLE_MISSING;
        }

        if (StringUtils.isBlank(form.getFormId())) {
            return Constants.ResponseMessages.FORM_ID_MISSING;
        }
        if (form.getFields() == null || form.getFields().isEmpty()) {
            return Constants.ResponseMessages.FIELD_MISSING;
        }
        if (form.getClientVersion() == null) {
            return Constants.ResponseMessages.CLIENT_VERSION_MISSING;
        } else if (form.getClientVersion() <= 0.0f) {
            return Constants.ResponseMessages.INVALID_CLIENT_VERSION;
        }
        List<Integer> fieldOrders = new ArrayList<>();
        for (FieldMeta field : form.getFields()) {
            if (StringUtils.isBlank(field.getFieldType())) {
                return Constants.ResponseMessages.FIELD_TYPE_MISSING;
            }
            if (StringUtils.isBlank(field.getName())) {
                return Constants.ResponseMessages.FIELD_NAME_MISSING;
            }
            if (field.getOrder() == null) {
                return Constants.ResponseMessages.FIELD_ORDER_MISSING;
            } else if (field.getOrder() <= 0 || fieldOrders.contains(field.getOrder())) {
                return Constants.ResponseMessages.INVALID_FIELD_ORDER;
            }
            fieldOrders.add(field.getOrder());
        }
        return Constants.ResponseCodes.SUCCESS;

    }

    public String validateSubmittedForm(FormSubmissionRequest submitRequest, String userId) throws IOException {

        Map<String, Object> userData = utilityService.getUsersReadData(userId);
        if (CollectionUtils.isEmpty(userData)) {
            return Constants.ResponseMessages.INVALID_USER_ID;
        }
        if (submitRequest == null) {
            return Constants.ResponseMessages.CHECK_REQUEST_PARAMS;
        }
        if (StringUtils.isBlank(submitRequest.getFormId())) {
            return Constants.ResponseMessages.FORM_ID_MISSING;
        }
        if (StringUtils.isBlank(submitRequest.getContextId())) {
            return Constants.ResponseMessages.CONTEXT_ID_MISSING;
        }
        if (StringUtils.isBlank(submitRequest.getContextName())) {
            return Constants.ResponseMessages.CONTEXT_NAME_MISSING;
        }
        if (StringUtils.isBlank(submitRequest.getStatus())) {
            return Constants.ResponseMessages.SUBMISSION_STATUS_MISSING;
        }
        String status = submitRequest.getStatus().toUpperCase();
        if (!Status.DRAFT.name().equals(status) && !Status.SUBMITTED.name().equals(status)) {
            return Constants.ResponseMessages.INVALID_SUBMISSION_STATUS;
        }
        if (submitRequest.getResponses() == null || submitRequest.getResponses().isEmpty()) {
            if (Status.DRAFT.name().equals(status)) {
                // Allow empty questions in draft
                return Constants.ResponseCodes.SUCCESS;
            }
            return Constants.ResponseMessages.USER_SUBMISSION_RESPONSE_MISSING;
        }

        // Only validate answers if submitting
        if (!Status.DRAFT.name().equals(status)) {
            int index = 0;
            for (QuestionResponse qr : submitRequest.getResponses()) {
                index++;
                if (qr == null) {
                    return Constants.ResponseMessages.INVALID_USER_RESPONSE + index;
                }
                if (StringUtils.isBlank(qr.getQuestion())) {
                    return Constants.ResponseMessages.QUESTION_TEXT_MISSING + index;
                }
                if (qr.getAnswer() == null || qr.getAnswer().toString().trim().isEmpty()) {
                    return Constants.ResponseMessages.ANSWER_MISSING_FOR_QUESTION + qr.getQuestion();
                }
                if (StringUtils.isBlank(qr.getAnswerType())) {
                    return Constants.ResponseMessages.ANSWER_TYPE_MISSING_FOR_QUESTION + qr.getQuestion();
                }
            }
        }

        return Constants.ResponseCodes.SUCCESS;
    }

    public void validateFormStatus(FormRequest form) {
        if (StringUtils.isNotBlank(form.getStatus()) && form.getStatus().equalsIgnoreCase(Status.DRAFT.name())) {
            form.setStatus(Status.DRAFT.name());
        } else if (StringUtils.isNotBlank(form.getStatus())
                && form.getStatus().equalsIgnoreCase(Status.UNPUBLISH.name())) {
            form.setStatus(Status.UNPUBLISH.name());
        } else {
            form.setStatus(Status.PUBLISH.name());
        }
    }

    public String validateSearchFilters(Map<String, Object> filters) {

        if (filters == null || filters.isEmpty()) {
            return Constants.ResponseCodes.SUCCESS;
        }
        List<String> allowed = appConfig.getAllowedSearchFiltersKeys();
        List<String> invalidFields = new ArrayList<>();
        for (String field : filters.keySet()) {
            if (!allowed.contains(field)) {
                invalidFields.add(field);
            }
        }
        if (!invalidFields.isEmpty()) {
            return "Unsupported filter fields: " + String.join(", ", invalidFields);
        }
        return Constants.ResponseCodes.SUCCESS;
    }

    public String validateCreateAssignment(FormRequest request, String userId) throws IOException {
        Map<String, Object> userData = utilityService.getUsersReadData(userId);
        if (MapUtils.isEmpty(userData)) {
            return Constants.ResponseMessages.INVALID_USER_ID;
        }

        if (request == null) {
            return Constants.ResponseMessages.CHECK_REQUEST_PARAMS;
        }

        if (StringUtils.isBlank(request.getTitle())) {
            return Constants.ResponseMessages.TITLE_MISSING;
        }

        Map<String, Object> props = request.getAdditionalProperties();
        if (MapUtils.isEmpty(props)) {
            return Constants.ResponseMessages.ADDITIONAL_PROPERTIES_MISSING;
        }

        if (props.get(Constants.BATCH_ID) == null ||
                StringUtils.isBlank(props.get(Constants.BATCH_ID).toString())) {
            return Constants.ResponseMessages.BATCH_ID_MISSING;
        }

        if (props.get(Constants.COURSE_ID) == null ||
                StringUtils.isBlank(props.get(Constants.COURSE_ID).toString())) {
            return Constants.ResponseMessages.COURSE_ID_MISSING;
        }

        if (props.get(Constants.ASSIGNMENT_URL) == null ||
                StringUtils.isBlank(props.get(Constants.ASSIGNMENT_URL).toString())) {
            return Constants.ResponseMessages.ASSIGNMENT_URL_MISSING;
        }

        return Constants.ResponseCodes.SUCCESS;
    }

    public String validateFeedback(FeedbackRequest submitRequest, String userId) throws IOException {

        Map<String, Object> userData = utilityService.getUsersReadData(userId);
        if (CollectionUtils.isEmpty(userData)) {
            return Constants.ResponseMessages.INVALID_USER_ID;
        }
        if (StringUtils.isBlank(submitRequest.getFormId())) {
            return Constants.ResponseMessages.FORM_ID_MISSING;
        }
        if (StringUtils.isBlank(submitRequest.getContextId())) {
            return Constants.ResponseMessages.CONTEXT_ID_MISSING;
        }
        return Constants.ResponseCodes.SUCCESS;
    }

    public String validateAnswerForAssignment(FormSubmissionRequest submitRequest, String userId) throws IOException {

        Map<String, Object> userData = utilityService.getUsersReadData(userId);
        if (CollectionUtils.isEmpty(userData)) {
            return Constants.ResponseMessages.INVALID_USER_ID;
        }
        if (StringUtils.isBlank(submitRequest.getFormId())) {
            return Constants.ResponseMessages.FORM_ID_MISSING;
        }
        if (StringUtils.isBlank(submitRequest.getSubmitUrl())) {
            return Constants.ResponseMessages.SUBMIT_URL_MISSING;
        }
        if (StringUtils.isBlank(submitRequest.getStatus())) {
            return Constants.ResponseMessages.MISSING_ASSIGNMENT_SUBMISSION_STATUS;
        }
        return Constants.ResponseCodes.SUCCESS;
    }

}
