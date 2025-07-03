package com.tarento.formservice.modelsv2;

import lombok.Data;

import java.util.List;

@Data
public class FormRequest {
    private String id;
    private String formId;
    private String title;
    private String status;
    private List<Meta> meta;
    private List<FieldMeta> mandatoryFields;
    private Float clientVersion;
    private List<FieldMeta> fields;
}

