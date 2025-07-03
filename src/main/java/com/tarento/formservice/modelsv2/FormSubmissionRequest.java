package com.tarento.formservice.modelsv2;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class FormSubmissionRequest {
    private String formId;
    private String formData;
    private String status;
    private Long timestamp;
    private Integer version;
    private List<QuestionResponse> responses;
    private List<Meta> meta;
    private InfoObject infoObject;
}

