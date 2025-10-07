package com.tarento.formservice.modelsv2;

import lombok.Data;
import lombok.ToString;

@Data
@ToString(includeFieldNames = true)
public class Meta {
    private String key;
    private String value;
}
