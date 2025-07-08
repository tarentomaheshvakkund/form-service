package com.tarento.formservice.service.impl;

import com.tarento.formservice.service.UtilityService;
import com.tarento.formservice.utils.AppConfiguration;
import com.tarento.formservice.utils.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class UtilityServiceImpl implements UtilityService {

    @Autowired
    RestTemplate restTemplate;

    @Autowired
    OutboundRequestHandlerServiceImpl outboundRequestHandlerService;

    @Autowired
    AppConfiguration appConfig;

    @Override
    public Map<String, Object> getUsersReadData(String userId) {
        Map<String, String> header = new HashMap<>();
        Map<String, Object> readData = (Map<String, Object>) outboundRequestHandlerService
                .fetchUsingGetWithHeadersProfile(appConfig.getLearnerServiceUrl() + appConfig.getUserReadPath() + userId,
                        header);
        Map<String, Object> result = (Map<String, Object>) readData.get(Constants.RESULT);
        Map<String, Object> responseMap = (Map<String, Object>) result.get(Constants.RESPONSE);
        return responseMap;
    }
}
