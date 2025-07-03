package com.tarento.formservice.modelsv2;

import lombok.Data;

import java.util.Map;

@Data
public class Value {
    private String heading;
    private String subHeading;
    private String key;
    private Float value;
    private Map<String, Object> additionalProperties;
}

