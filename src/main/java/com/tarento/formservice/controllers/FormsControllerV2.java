package com.tarento.formservice.controllers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tarento.formservice.modelsv2.FeedbackRequest;
import com.tarento.formservice.modelsv2.FormRequest;
import com.tarento.formservice.modelsv2.FormSubmissionRequest;
import com.tarento.formservice.modelsv2.SearchCriteria;
import com.tarento.formservice.service.FormsServiceV2;
import com.tarento.formservice.utils.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping(PathRoutes.FormServiceApi.FORMS_ROOT_V2)
public class FormsControllerV2 {

    @Autowired
    private FormsServiceV2 formsService;

    @PostMapping(value = PathRoutes.FormServiceApi.CREATE_FORM)
    public ResponseEntity<Object> createForm(
            @RequestBody FormRequest form,
            @RequestHeader(Constants.Parameters.X_USER_ID) String userId) throws IOException {
        ApiResponse response = formsService.createForm(form, userId);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @PostMapping(value = PathRoutes.FormServiceApi.UPDATE_FORM)
    public ResponseEntity<?> updateForm(
            @RequestBody FormRequest form,
            @RequestHeader(Constants.Parameters.X_USER_ID) String userId) throws IOException {
        ApiResponse response = formsService.updateForm(form, userId);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_FORM_BY_ID)
    public ResponseEntity<?> getFormById(
            @RequestHeader(value = Constants.Parameters.X_USER_ID, required = false) String userId,
            @RequestParam(Constants.FORM_ID) String formId) throws JsonProcessingException {
        ApiResponse response = formsService.getFormById(formId);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @PostMapping(value = PathRoutes.FormServiceApi.SEARCH)
    public ResponseEntity<?> searchForm(@RequestBody SearchCriteria criteria) throws JsonProcessingException {
        ApiResponse response = formsService.searchForms(criteria);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @PostMapping(value = PathRoutes.FormServiceApi.SAVE_FORM_SUBMIT)
    public ResponseEntity<?> submitForm(
            @RequestHeader(value = Constants.Parameters.X_USER_ID) String userId,
            @RequestBody FormSubmissionRequest request) throws IOException {

        ApiResponse response = formsService.submitForm(request, userId);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_APPLICATIONS_BY_ID)
    public ResponseEntity<?> getUserApplicationById(
            @RequestHeader(value = Constants.Parameters.X_USER_ID) String userId,
            @RequestParam(Constants.FORM_ID) String formId,
            @RequestParam(Constants.CONTEXT_ID) String contextId,
            @RequestParam(value = Constants.STATUS, required = false) String status) throws IOException {

        ApiResponse response = formsService.getUserSavedForm(formId, status, userId, contextId);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @GetMapping(value = PathRoutes.FormServiceApi.GET_ALL_APPLICATIONS)
    public ResponseEntity<?> getAllSubmittedApplications(
            @RequestParam(value = Constants.FORM_ID) String formId) throws JsonProcessingException {
        ApiResponse response = formsService.getAllApplications(formId);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @PostMapping(value = PathRoutes.FormServiceApi.FORM_SUBMISSION_SEARCH)
    public ResponseEntity<?> searchUserFeedbackForms(@RequestBody SearchCriteria criteria) throws JsonProcessingException {
        ApiResponse response = formsService.searchUserFeedbackForms(criteria);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @PostMapping(value = PathRoutes.FormServiceApi.UPDATE_ASSIGNMENT_FEEDBACK)
    public ResponseEntity<?> updateAssignmentFeedback(
            @RequestHeader(value = Constants.Parameters.X_USER_ID) String userId,
            @RequestBody FeedbackRequest request) throws IOException {

        ApiResponse response = formsService.saveFeedback(request, userId);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @PutMapping(value = PathRoutes.FormServiceApi.PREVIEW_ANSWER_ASSIGNMENT)
    public ResponseEntity<?> saveOrUpdateAnswer(
            @RequestHeader(value = Constants.Parameters.X_USER_ID) String userId,
            @RequestBody FormSubmissionRequest request) throws IOException {
        ApiResponse response = formsService.processAssignmentAnswer(request, userId, true);
        return new ResponseEntity<>(response, response.getResponseCode());
    }


    @PostMapping(value = PathRoutes.FormServiceApi.SUBMIT_ANSWER_ASSIGNMENT)
    public ResponseEntity<?> submitAnswer(
            @RequestHeader(value = Constants.Parameters.X_USER_ID) String userId,
            @RequestBody FormSubmissionRequest request) throws IOException {
        ApiResponse response = formsService.processAssignmentAnswer(request, userId, false);
        return new ResponseEntity<>(response, response.getResponseCode());
    }

    @PostMapping(value = PathRoutes.FormServiceApi.BULK_GET_APPLICATIONS_BY_ID)
    public ResponseEntity<?> getUserApplicationsBulk(@RequestBody Map<String, Object> requestBody) throws IOException {
        ApiResponse response = formsService.getUserSavedFormsBulk(requestBody);
        return new ResponseEntity<>(response, response.getResponseCode());
    }
}
