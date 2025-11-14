package com.tarento.formservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tarento.formservice.model.IncomingData;
import com.tarento.formservice.models.FormDetail;
import com.tarento.formservice.modelsv2.FeedbackRequest;
import com.tarento.formservice.modelsv2.FormRequest;
import com.tarento.formservice.modelsv2.FormSubmissionRequest;
import com.tarento.formservice.modelsv2.SearchCriteria;
import com.tarento.formservice.utils.ApiResponse;

import java.io.IOException;
import java.util.Map;

public interface FormsServiceV2 {

    public ApiResponse createForm(FormRequest form, String userId) throws IOException;
    public ApiResponse updateForm(FormRequest request, String userId) throws IOException;
    public ApiResponse getFormById(String formId);
    public ApiResponse searchForms(SearchCriteria criteria);
    public ApiResponse submitForm(FormSubmissionRequest request, String userId) throws IOException;
    public ApiResponse getUserSavedForm(String formId, String status, String userId, String contextId);
    public ApiResponse getAllApplications(String formId);
    public ApiResponse searchUserFeedbackForms(SearchCriteria criteria);
    public ApiResponse saveFeedback(FeedbackRequest feedbackRequest, String userId) throws IOException;
    public ApiResponse processAssignmentAnswer(FormSubmissionRequest request, String userId, boolean isDraft) throws IOException;
    public ApiResponse getUserSavedFormsBulk(Map<String, Object> requestBody);
    public ApiResponse submitFormV1ToV2(IncomingData incomingData, String submittedBy) throws IOException;
}
