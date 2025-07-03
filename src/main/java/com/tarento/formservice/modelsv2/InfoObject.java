package com.tarento.formservice.modelsv2;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class InfoObject {
    private Map<String, Object> infoObject;
}

