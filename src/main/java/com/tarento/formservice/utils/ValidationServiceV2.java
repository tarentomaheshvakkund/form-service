package com.tarento.formservice.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tarento.formservice.modelsv2.FieldMeta;
import com.tarento.formservice.modelsv2.FormRequest;
import com.tarento.formservice.modelsv2.FormSubmissionRequest;
import com.tarento.formservice.modelsv2.QuestionResponse;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class ValidationServiceV2 {

    public static final Logger LOGGER = LoggerFactory.getLogger(ValidationService.class);

    @Autowired
    AppConfiguration appConfig;

    public enum Status {
        DRAFT,
        SUBMITTED,
        PUBLISH,
        UNPUBLISH
    }

    public String validateCreateForm(FormRequest form) throws JsonProcessingException {

        if (form == null) {
            return Constants.ResponseMessages.CHECK_REQUEST_PARAMS;
        }
        // validate for create operation
        if (StringUtils.isBlank(form.getTitle())) {
            return Constants.ResponseMessages.TITLE_MISSING;
        }
        if (form.getFields() == null || form.getFields().isEmpty()) {
            return Constants.ResponseMessages.FIELD_MISSING;
        }
        List<Integer> fieldOrders = new ArrayList<>();
        for (FieldMeta field : form.getFields()) {
            if (StringUtils.isBlank(field.getName())) {
                return Constants.ResponseMessages.FIELD_NAME_MISSING;
            }
            if (field.getOrder() == null || field.getOrder() == 0 || fieldOrders.contains(field.getOrder())) {
                return Constants.ResponseMessages.FIELD_ORDER_MISSING;
            }
            fieldOrders.add(field.getOrder());
            if (StringUtils.isBlank(field.getFieldType())) {
                field.setFieldType(Constants.FormFieldTypes.TEXT);
            }
        }
        return Constants.ResponseCodes.SUCCESS;

    }

    public String validateUpdateForm(FormRequest form) throws JsonProcessingException {

        if (form == null) {
            return Constants.ResponseMessages.CHECK_REQUEST_PARAMS;
        }
        // validate for update operation
        if (StringUtils.isBlank(form.getTitle())) {
            return Constants.ResponseMessages.TITLE_MISSING;
        }

        if (StringUtils.isBlank(form.getFormId())) {
            return Constants.ResponseMessages.FORM_ID_MISSING;
        }
        if (form.getFields() == null || form.getFields().isEmpty()) {
            return Constants.ResponseMessages.FIELD_MISSING;
        }

        if (StringUtils.isBlank(String.valueOf(form.getClientVersion()))) {
            return Constants.ResponseMessages.CLIENT_VERSION_MISSING;
        }
        List<Integer> fieldOrders = new ArrayList<>();
        for (FieldMeta field : form.getFields()) {
            if (StringUtils.isBlank(field.getName())) {
                return Constants.ResponseMessages.FIELD_NAME_MISSING;
            }
            if (field.getOrder() == null || field.getOrder() == 0 || fieldOrders.contains(field.getOrder())) {
                return Constants.ResponseMessages.FIELD_ORDER_MISSING;
            }
            fieldOrders.add(field.getOrder());
            if (StringUtils.isBlank(field.getFieldType())) {
                field.setFieldType(Constants.FormFieldTypes.TEXT);
            }
        }
        return Constants.ResponseCodes.SUCCESS;

    }


    public String validateSubmittedForm(FormSubmissionRequest submitRequest) {
        if (submitRequest == null) {
            return "Request must not be null";
        }

        if (StringUtils.isBlank(submitRequest.getFormId())) {
            return "Form ID is required.";
        }

        if (StringUtils.isBlank(submitRequest.getStatus())) {
            return "Submission status is missing";
        }

        String status = submitRequest.getStatus().toUpperCase();
        if (!Status.DRAFT.name().equals(status) && !Status.SUBMITTED.name().equals(status)) {
            return "Invalid status. Allowed values: DRAFT, SUBMITTED.";
        }

        if (submitRequest.getResponses() == null || submitRequest.getResponses().isEmpty()) {
            if (Status.DRAFT.name().equals(status)) {
                // Allow empty questions in draft
                return Constants.ResponseCodes.SUCCESS;
            }
            return "Responses must not be empty.";
        }

        // Only validate answers if submitting
        if (!Status.DRAFT.name().equals(status)) {
            int index = 0;
            for (QuestionResponse qr : submitRequest.getResponses()) {
                index++;
                if (qr == null) {
                    return "Invalid response at position " + index;
                }
                if (StringUtils.isBlank(qr.getQuestion())) {
                    return "Question text missing at position " + index;
                }
                if (qr.getAnswer() == null || qr.getAnswer().toString().trim().isEmpty()) {
                    return "Answer missing for question: " + qr.getQuestion();
                }
                if (StringUtils.isBlank(qr.getAnswerType())) {
                    return "Answer type missing for question: " + qr.getQuestion();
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

    public void validateSearchFilters(Map<String, Object> filters) {
        if (filters == null || filters.isEmpty()) {
            return;
        }
        List<String> allowed = appConfig.getAllowedSearchFiltersKeys();
        List<String> invalidFields = new ArrayList<>();
        for (String field : filters.keySet()) {
            if (!allowed.contains(field)) {
                invalidFields.add(field);
            }
        }
        if (!invalidFields.isEmpty()) {
            throw new IllegalArgumentException("Unsupported filter fields: " + String.join(", ", invalidFields));
        }
    }

}
