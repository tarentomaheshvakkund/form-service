package com.tarento.formservice.modelsv2;

import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@Builder
@ToString(includeFieldNames = true)
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@AllArgsConstructor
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

