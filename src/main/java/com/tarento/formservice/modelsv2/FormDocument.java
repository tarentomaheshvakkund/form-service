package com.tarento.formservice.modelsv2;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ToString(includeFieldNames = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class FormDocument {
    private String formId;
    private String contextType;
    private String title;
    private String status;
    private String updatedBy;
    private Long updatedDate;
    private String createdBy;
    private Long createdDate;
    private List<Meta> meta;
    private List<FieldMeta> mandatoryFields;
    private Float version;
    private Float clientVersion;
    private Map<String, Object> additionalProperties;
}

