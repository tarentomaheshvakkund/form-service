package com.tarento.formservice.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tarento.formservice.config.cassandrautils.CassandraConnectionManagerImpl;
import com.tarento.formservice.config.cassandrautils.CassandraOperationImpl;
import com.tarento.formservice.config.redis.cache.CacheService;
import com.tarento.formservice.service.UtilityService;
import com.tarento.formservice.utils.AppConfiguration;
import com.tarento.formservice.utils.Constants;
import com.tarento.formservice.utils.ProjectUtil;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class UtilityServiceImpl implements UtilityService {

    public static final Logger logger = LoggerFactory.getLogger(UtilityServiceImpl.class);

    @Autowired
    RestTemplate restTemplate;

    @Autowired
    AppConfiguration appConfig;

    @Autowired
    CacheService cacheService;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private CassandraOperationImpl cassandraOperation;

    @Autowired
    private ProjectUtil projectUtil;

    @Override
    public Map<String, Object> getUsersReadData(String userId) throws IOException {
        String cacheKey = Constants.USER + ":basicProfile:" + userId;
        String cachedJson = cacheService.getCache(cacheKey);
        if (StringUtils.isNotBlank(cachedJson)) {
            try {
                return mapper.readValue(cachedJson, new TypeReference<Map<String, Object>>() {
                });
            } catch (IOException e) {
                logger.warn("Failed to parse cached data for userId {}", userId, e);
            }
        }
        return fetchFromDatabase(userId);
    }

    private Map<String, Object> fetchFromDatabase(String userId) {
        Map<String, Object> queryParams = Collections.singletonMap(Constants.ID, userId);
        List<Map<String, Object>> records = cassandraOperation.getRecordsByPropertiesByKey(
                Constants.KEYSPACE_SUNBIRD, Constants.USER, queryParams, appConfig.getBasicProfileFields(), null);

        if (records == null || records.isEmpty())
            return null;
        Map<String, Object> record = records.get(0);
        String profileDetailsJson = (String) record.get(Constants.PROFILE_DETAILS);

        try {
            if (profileDetailsJson != null) {
                Map<String, Object> profileDetailsMap = projectUtil.parseMap(profileDetailsJson);
                record.put(Constants.PROFILE_DETAILS, profileDetailsMap);
            }
        } catch (IOException e) {
            logger.warn("Invalid profileDetails JSON for userId: {}", userId, e);
            record.remove(Constants.PROFILE_DETAILS);
        }

        return record;
    }
}
