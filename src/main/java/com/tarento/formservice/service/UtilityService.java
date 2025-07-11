package com.tarento.formservice.service;

import java.io.IOException;
import java.util.Map;

public interface UtilityService {

    public Map<String, Object> getUsersReadData(String userId) throws IOException;
}
