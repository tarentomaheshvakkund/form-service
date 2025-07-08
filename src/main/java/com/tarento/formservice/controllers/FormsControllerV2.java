package com.tarento.formservice.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tarento.formservice.modelsv2.FormRequest;
import com.tarento.formservice.modelsv2.FormSubmissionRequest;
import com.tarento.formservice.modelsv2.SearchCriteria;
import com.tarento.formservice.service.FormsServiceV2;
import com.tarento.formservice.service.UtilityService;
import com.tarento.formservice.utils.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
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

    @Autowired
    private UtilityService utilityService;

    @PostMapping(value = PathRoutes.FormServiceApi.CREATE_FORM)
    public ResponseEntity<?> createForm(
            @RequestBody FormRequest form,
            @RequestHeader(Constants.Parameters.X_USER_ID) String userId) throws IOException {

        String validation = validationService.validateCreateForm(form, userId);
        if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
            return ResponseGenerator.badRequest(validation);
        }
        validationService.validateFormStatus(form);
        return ResponseGenerator.buildResponse(formsService.createForm(form, userId));
    }


    @PostMapping(value = PathRoutes.FormServiceApi.UPDATE_FORM)
    public ResponseEntity<?> updateForm(
            @RequestBody FormRequest form,
            @RequestHeader(Constants.Parameters.X_USER_ID) String userId) throws IOException {

        String validation = validationService.validateUpdateForm(form, userId);
        if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
            return ResponseGenerator.badRequest(validation);
        }

        validationService.validateFormStatus(form);
        return ResponseGenerator.buildResponse(formsService.updateForm(form, userId));
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_FORM_BY_ID)
    public ResponseEntity<?> getFormById(
            @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String userId,
            @RequestParam(Constants.FORM_ID) String formId) throws JsonProcessingException {

        if (isInvalid(formId)) {
            return ResponseGenerator.badRequest(Constants.ResponseMessages.FORM_ID_MISSING);
        }

        return ResponseGenerator.buildResponse(formsService.getFormById(formId));
    }


    @PostMapping(value = PathRoutes.FormServiceApi.SEARCH)
    public ResponseEntity<?> searchForm(@RequestBody SearchCriteria criteria) throws JsonProcessingException {
        String validation = validationService.validateSearchFilters(criteria.getFilters());
        if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
            return ResponseGenerator.badRequest(validation);
        }
        return ResponseGenerator.buildResponse(formsService.searchForms(criteria));
    }


    @PostMapping(value = PathRoutes.FormServiceApi.SAVE_FORM_SUBMIT)
    public ResponseEntity<?> submitForm(
            @RequestHeader(value = Constants.Parameters.X_USER_ID) String userId,
            @RequestBody FormSubmissionRequest request) throws IOException {

        String validation = validationService.validateSubmittedForm(request, userId);
        if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
            return ResponseGenerator.badRequest(validation);
        }
        return ResponseGenerator.buildResponse(formsService.submitForm(request, userId));
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_APPLICATIONS_BY_ID)
    public ResponseEntity<?> getUserApplicationById(
            @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String userId,
            @RequestParam(Constants.FORM_ID) String formId,
            @RequestParam(Constants.STATUS) String status) throws JsonProcessingException {

        Map<String, Object> userData = utilityService.getUsersReadData(userId);
        if (CollectionUtils.isEmpty(userData)) {
            return ResponseGenerator.badRequest(Constants.ResponseMessages.INVALID_USER_ID);
        }
        if (isInvalid(formId)) {
            return ResponseGenerator.badRequest(Constants.ResponseMessages.FORM_ID_MISSING);
        }
        return ResponseGenerator.buildResponse(formsService.getUserSavedForm(formId, status, userId));
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_ALL_APPLICATIONS)
    public ResponseEntity<?> getAllSubmittedApplications(
            @RequestParam(value = Constants.FORM_ID) String formId) throws JsonProcessingException {
        if (isInvalid(formId)) {
            return ResponseGenerator.badRequest(Constants.ResponseMessages.FORM_ID_MISSING);
        }
        return ResponseGenerator.buildResponse(formsService.getAllApplications(formId));
    }


    @PostMapping(value = PathRoutes.FormServiceApi.FORM_SUBMISSION_SEARCH)
    public ResponseEntity<?> searchUserFeedbackForms(@RequestBody SearchCriteria criteria) throws JsonProcessingException {
        String validation = validationService.validateSearchFilters(criteria.getFilters());
        if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
            return ResponseGenerator.badRequest(validation);
        }
        return ResponseGenerator.buildResponse(formsService.searchUserFeedbackForms(criteria));
    }

    private boolean isInvalid(String value) {
        return StringUtils.isBlank(value);
    }

}
