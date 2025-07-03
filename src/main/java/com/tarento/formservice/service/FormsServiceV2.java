package com.tarento.formservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tarento.formservice.models.FormDetail;
import com.tarento.formservice.modelsv2.FormRequest;
import com.tarento.formservice.modelsv2.FormSubmissionRequest;
import com.tarento.formservice.modelsv2.SearchCriteria;

import java.io.IOException;
import java.util.Map;

public interface FormsServiceV2 {

    public Map<String, Object> createForm(FormRequest form, String userId) throws IOException;
    public Map<String, Object> updateForm(FormRequest request, String userId) throws IOException;
    public Map<String, Object> getFormById(String formId);
    public Map<String, Object> searchForms(SearchCriteria criteria);
    public Map<String, Object> submitForm(FormSubmissionRequest request, String userId) throws IOException;
    public Map<String, Object> getUserSavedForm(String formId, String status, String userId);
    public Map<String, Object> getAllApplications(String formId);
    public Map<String, Object> searchUserFeedbackForms(SearchCriteria criteria);
}
