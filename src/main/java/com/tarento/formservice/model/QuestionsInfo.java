package com.tarento.formservice.model;

import java.util.List;

public class QuestionsInfo {

    private Object name;

    private Object fieldType;

    private Object order;

    private List<AdditionalProperties> values;

    private List<String> additionalProperties;

    public Object getName() {
        return name;
    }

    public void setName(Object name) {
        this.name = name;
    }

    public Object getFieldType() {
        return fieldType;
    }

    public void setFieldType(Object fieldType) {
        this.fieldType = fieldType;
    }

    public Object getOrder() {
        return order;
    }

    public void setOrder(Object order) {
        this.order = order;
    }

    public List<String> getAdditionalProperties() {
        return additionalProperties;
    }

    public void setAdditionalProperties(List<String> additionalProperties) {
        this.additionalProperties = additionalProperties;
    }

    public List<AdditionalProperties> getValues() {
        return values;
    }

    public void setValues(List<AdditionalProperties> values) {
        this.values = values;
    }

}
