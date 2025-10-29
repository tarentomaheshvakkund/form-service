package com.tarento.formservice.modelsv2;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(includeFieldNames = true)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class FieldDocument {
    private String contextType;
    private String formId;
    private String refApi;
    private String logicalGroupCode;
    private String name;
    private String fieldType;
    private List<Value> values;
    private Integer order;
    private Boolean isRequired;
    private Boolean notApplicable;
    private String sectionId;
    private String parentId;
    private Boolean hidden;
    private Map<String, Object> additionalProperties;
}

