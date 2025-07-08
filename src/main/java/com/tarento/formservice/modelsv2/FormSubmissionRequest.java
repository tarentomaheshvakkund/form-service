package com.tarento.formservice.modelsv2;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class FormSubmissionRequest {
    private String formId;
    private String status;
    private Long timestamp;
    private Integer version;
    private List<QuestionResponse> responses;
    private Map<String, Object> submissionMeta;
}

