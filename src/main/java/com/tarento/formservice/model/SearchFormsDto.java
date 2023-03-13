package com.tarento.formservice.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class SearchFormsDto {

    private List<String> courseIds;


    @JsonProperty("IsCourseSelected")
    private boolean IsCourseSelected;


    private String formId;

    public List<String> getCourseIds() {
        return courseIds;
    }

    public void setCourseIds(List<String> courseIds) {
        this.courseIds = courseIds;
    }

    public boolean isCourseSelected() {
        return IsCourseSelected;
    }

    public void setCourseSelected(boolean courseSelected) {
        IsCourseSelected = courseSelected;
    }

    public String getFormId() {
        return formId;
    }

    public void setFormId(String formId) {
        this.formId = formId;
    }


}
