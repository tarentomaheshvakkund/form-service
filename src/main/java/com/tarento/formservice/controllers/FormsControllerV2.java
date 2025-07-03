package com.tarento.formservice.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tarento.formservice.modelsv2.FormRequest;
import com.tarento.formservice.modelsv2.FormSubmissionRequest;
import com.tarento.formservice.modelsv2.SearchCriteria;
import com.tarento.formservice.service.FormsServiceV2;
import com.tarento.formservice.utils.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping(PathRoutes.FormServiceApi.FORMS_ROOT_V2)
public class FormsControllerV2 {

    @Autowired
    private ValidationServiceV2 validationService;

    @Autowired
    private FormsServiceV2 formsService;

    @PostMapping(value = PathRoutes.FormServiceApi.CREATE_FORM)
    public String createForm(@RequestBody FormRequest form,
                               @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String userId)
            throws IOException {
        String validation = validationService.validateCreateForm(form);
        if (validation.equals(Constants.ResponseCodes.SUCCESS)) {
            validationService.validateFormStatus(form);
            Map<String, Object> createResponse = formsService.createForm(form, userId);
            if (createResponse != null) {
                return ResponseGenerator.successResponse(createResponse);
            }
            return ResponseGenerator.failureResponse(Constants.ResponseCodes.PROCESS_FAIL);
        }
        return ResponseGenerator.failureResponse(validation);
    }

    @PostMapping(value = PathRoutes.FormServiceApi.UPDATE_FORM)
    public String updateForm(@RequestBody FormRequest form,
                               @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String userId)
            throws IOException {
        String validation = validationService.validateUpdateForm(form);
        if (validation.equals(Constants.ResponseCodes.SUCCESS)) {
            validationService.validateFormStatus(form);
            Map<String, Object> createResponse = formsService.updateForm(form, userId);
            if (createResponse != null) {
                return ResponseGenerator.successResponse(createResponse);
            }
            return ResponseGenerator.failureResponse(Constants.ResponseCodes.PROCESS_FAIL);
        }
        return ResponseGenerator.failureResponse(validation);
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_FORM_BY_ID, produces = MediaType.APPLICATION_JSON_VALUE)
    public String getFormById(
            @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String fullUserId,
            @RequestParam(value = Constants.FORM_ID, required = true) String formId) throws JsonProcessingException {
        if (!StringUtils.isEmpty(formId)) {
            Map<String, Object> response = formsService.getFormById(formId);
            if (response != null && Constants.ResponseCodes.SUCCESS.equals(response.get("status"))) {
                return ResponseGenerator.successResponse(response.get("data"));
            } else {
                return ResponseGenerator.failureResponse((String) response.get("message"));
            }

        } else {
            return ResponseGenerator.failureResponse(Constants.ResponseMessages.FORM_ID_MISSING);
        }
    }

    @PostMapping(value = PathRoutes.FormServiceApi.SEARCH, produces = MediaType.APPLICATION_JSON_VALUE)
    public String searchForm(@RequestBody SearchCriteria criteria) throws JsonProcessingException {
        try {
            validationService.validateSearchFilters(criteria.getFilters());
            Map<String, Object> result = formsService.searchForms(criteria);
            return ResponseGenerator.successResponse(result);
        } catch (Exception e) {
            return ResponseGenerator.failureResponse(e.getMessage());
        }
    }

    @PostMapping(value = PathRoutes.FormServiceApi.SAVE_FORM_SUBMIT)
    public String submitForm(
            @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String userId,
            @RequestBody FormSubmissionRequest request) throws IOException {

        String validation = validationService.validateSubmittedForm(request);
        if (validation.equals(Constants.ResponseCodes.SUCCESS)) {
            Map<String, Object> submitResponse = formsService.submitForm(request, userId);
            if (submitResponse != null && Constants.ResponseCodes.SUCCESS.equals(submitResponse.get("status"))) {
                return ResponseGenerator.successResponse(submitResponse);
            } else {
                return ResponseGenerator.failureResponse((String) submitResponse.get("message"));
            }
        }
        return ResponseGenerator.failureResponse(validation);
    }


    @GetMapping(value = PathRoutes.FormServiceApi.GET_APPLICATIONS_BY_ID, produces = MediaType.APPLICATION_JSON_VALUE)
    public String getUserApplicationById(
            @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String userId,
            @RequestParam(value = Constants.FORM_ID, required = true) String formId,
            @RequestParam(value = Constants.STATUS, required = true) String status) throws JsonProcessingException {
        if (!StringUtils.isEmpty(formId)) {
            Map<String, Object> response = formsService.getUserSavedForm(formId, status, userId);

            if (response != null && Constants.ResponseCodes.SUCCESS.equals(response.get("status"))) {
                return ResponseGenerator.successResponse(response.get("data"));
            } else {
                return ResponseGenerator.failureResponse((String) response.get("message"));
            }
        }
        return ResponseGenerator.failureResponse(Constants.ResponseCodes.PROCESS_FAIL);
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_ALL_APPLICATIONS, produces = MediaType.APPLICATION_JSON_VALUE)
    public String getAllSubmittedApplications(
            @RequestParam(value = Constants.FORM_ID, required = true) String formId) throws JsonProcessingException {
        if (!StringUtils.isEmpty(formId)) {
            Map<String, Object> response = formsService.getAllApplications(formId);

            if (response != null && Constants.ResponseCodes.SUCCESS.equals(response.get("status"))) {
                return ResponseGenerator.successResponse(response.get("data"));
            } else {
                return ResponseGenerator.failureResponse((String) response.get("message"));
            }
        }
        return ResponseGenerator.failureResponse(Constants.ResponseCodes.PROCESS_FAIL);
    }

    @PostMapping(value = PathRoutes.FormServiceApi.FORM_SUBMISSION_SEARCH, produces = MediaType.APPLICATION_JSON_VALUE)
    public String searchUserFeedbackForms(@RequestBody SearchCriteria criteria) throws JsonProcessingException {
        try {
            validationService.validateSearchFilters(criteria.getFilters());
            Map<String, Object> result = formsService.searchUserFeedbackForms(criteria);
            return ResponseGenerator.successResponse(result);
        } catch (Exception e) {
            return ResponseGenerator.failureResponse(e.getMessage());
        }
    }

}
