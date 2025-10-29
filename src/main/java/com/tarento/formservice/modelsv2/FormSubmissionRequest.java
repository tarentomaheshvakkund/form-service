package com.tarento.formservice.modelsv2;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;

import java.util.List;
import java.util.Map;

@Data
@Builder
@ToString(includeFieldNames = true)
public class FormSubmissionRequest {
    private String formId;
    private String contextId;
    private String contextName;
    private String status;
    private Long timestamp;
    private Integer version;
    private List<QuestionResponse> responses;
    private Map<String, Object> submissionMeta;
    private String submitUrl;
}

