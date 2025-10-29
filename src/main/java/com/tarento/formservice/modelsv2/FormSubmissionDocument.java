package com.tarento.formservice.modelsv2;

import lombok.*;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ToString(includeFieldNames = true)
public class FormSubmissionDocument {
    private String formId;
    private String contextId;
    private String contextName;
    private String applicationId; // Optional
    private Integer version;
    private String status;
    private String submittedBy; // user id
    private String fullName;    // user full name
    private Date submittedDate;
    private String updatedBy;
    private Date updatedDate;
    private List<QuestionResponse> responses;
    private Map<String, Object> submissionMeta;
    private String submitUrl;
}

