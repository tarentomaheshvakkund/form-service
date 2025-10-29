package com.tarento.formservice.modelsv2;

import lombok.Data;
import lombok.ToString;

import java.util.List;
import java.util.Map;


@Data
@ToString(includeFieldNames = true)
public class SearchCriteria {
    private String query;
    private Map<String, Object> filters; // e.g., formId, status, userId
    private Integer page;
    private Integer size;
    private String sortBy;
    private String sortOrder;
    private String groupBy;
    private List<String> fields;
}

