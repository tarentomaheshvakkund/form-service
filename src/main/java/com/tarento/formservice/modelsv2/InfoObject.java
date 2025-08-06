package com.tarento.formservice.modelsv2;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;

import java.util.Map;

@Data
@Builder
@ToString(includeFieldNames = true)
public class InfoObject {
    private Map<String, Object> infoObject;
}

