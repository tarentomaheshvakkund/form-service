package com.tarento.formservice.modelsv2;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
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
}

