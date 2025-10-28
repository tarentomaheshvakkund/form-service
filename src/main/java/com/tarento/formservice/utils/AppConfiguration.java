package com.tarento.formservice.utils;

import org.codehaus.jackson.map.ObjectMapper;
import org.codehaus.jackson.type.TypeReference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

import lombok.Getter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Configuration
@SuppressWarnings("all")
@Getter
@PropertySource(value = { "/application.properties" })
public class AppConfiguration {

	@Value("${services.esindexer.host}")
	private String elasticHost;
	
	@Value("${services.esindexer.host.name}")
	private String elasticHostName;
	
	@Value("${services.esindexer.host.port}")
	private int elasticPort;

	@Value("${services.esindexer.username}")
	private String elasticUsername;

	@Value("${services.esindexer.password}")
	private String elasticPassword;

	@Value("${es.fs.forms.index.name}")
	private String formIndex;

	@Value("${es.fs.formsdata.index.name}")
	private String formDataIndex;

	@Value("${es.fs.formstag.index.name}")
	private String formTagIndex;

	@Value("${cloud_storage_type}")
	private String provider;

	@Value("${azure_storage_container}")
	private String containerName;

	@Value("${azure_storage_key}")
	private String identity;

	@Value("${azure_storage_secret}")
	private String credential;

	@Value("${mail.smtp.host}")
	private String smtpHost;

	@Value("${mail.smtp.auth}")
	private String smtpAuth;

	@Value("${mail.smtp.port}")
	private String smtpPort;

	@Value("${mail.smtp.user}")
	private String smtpUser;

	@Value("${mail.smtp.password}")
	private String smtpPassword;

	@Value("${mail.smtp.email}")
	private String smtpEmail;

	@Value("${es.fs.state.index.name}")
	private String formStateIndex;

	@Value("${es.fs.statematrix.index.name}")
	private String formStateMatrixIndex;

	@Value("${es.fs.workflowlog.index.name}")
	private String workflowLogIndex;

	@Value("${user.routes.host.url}")
	private String userServiceHost;

	@Value("${user.routes.getalluser.url}")
	private String getAllUserApiPath;

	@Value("${es.fs.activitylog.index.name}")
	private String activityLogIndex;

	@Value("${user.routes.getuserbyid.url}")
	private String getUserByIdAPI;

	@Value("${fcm.service.account.filename}")
	private String fcmFileName;

	@Value("${user.routes.getuserdevicetoken}")
	private String getUserDeviceTokenAPI;

	@Value("${kafka.topics.nps.survey.submission}")
	private String surveyKafkaTopic;

	@Value("${es.fs.forms.index.name.v2}")
	private String formIndexV2;

	@Value("${es.fs.formsdata.index.name.v2}")
	private String formDataIndexV2;

	@Value("${max.allowed.page}")
	private String maxAllowedPage;

	@Value("${max.allowed.page.size}")
	private String maxAllowedPageSize;

	@Value("${allowed.search.filters.keys}")
	private String allowedSearchFiltersKeys;

	@Value("${max.allowed.form.fields.size.create}")
	private String maxAllowedFormFieldsSizeCreate;

	@Value("${redis.host.name}")
	private String redisHostName;

	@Value("${redis.port}")
	private String redisPort;

	@Value("${cb.redis.maxIdle}")
	private Integer redisMaxIdle;

	@Value("${cb.redis.maxTotal}")
	private Integer redisMaxTotal;

	@Value("${cb.redis.minIdle}")
	private Integer redisMinIdle;

	@Value("${cb.redis.testOnBorrow}")
	private Boolean redisTestOnBorrow;

	@Value("${cb.redis.testOnReturn}")
	private Boolean redisTestOnReturn;

	@Value("${cb.redis.testWhileIdle}")
	private Boolean redisTestWhileIdle;

	@Value("${cb.redis.minEvictableIdleTimeMillis}")
	private Long redisMinEvictableIdleTimeMillis;

	@Value("${cb.redis.numTestsPerEvictionRun}")
	private Integer redisNumTestsPerEvictionRun;

	@Value("${cb.redis.blockWhenExhausted}")
	private Boolean redisBlockWhenExhausted;

	@Value("${basic.profile.fields}")
	private String basicProfileFields;

	@Value("${max.allowed.form.fields.size.search}")
	private String maxAllowedFormFieldsSizeSearch;

	@Value("${get.all.applications.response.size}")
	private String getAllApplicationsResponseSize;

	@Value("${es.search.timeout}")
	private String esSearchTimeout;

	@Value("${allowed.fields.contexttype.map}")
	private String allowedFieldsContextTypeMap;

    @Value("${allowed.form.contexttype.list}")
    private String allowedFormContextTypeList;

    @Value("${max.allowed.filter.list.size}")
    private int maxAllowedFilterListSize;

    @Value("${forms.bulk.maxLimit}")
    private int maxBulkFetchLimit;

    public String getFormTagIndex() {
		return formTagIndex;
	}

	public void setFormTagIndex(String formTagIndex) {
		this.formTagIndex = formTagIndex;
	}

	public String getElasticHostName() {
		return elasticHostName;
	}

	public void setElasticHostName(String elasticHostName) {
		this.elasticHostName = elasticHostName;
	}

	public String getFcmFileName() {
		return fcmFileName;
	}

	public void setFcmFileName(String fcmFileName) {
		this.fcmFileName = fcmFileName;
	}

	public String getGetUserDeviceTokenAPI() {
		return getUserDeviceTokenAPI;
	}

	public void setGetUserDeviceTokenAPI(String getUserDeviceTokenAPI) {
		this.getUserDeviceTokenAPI = getUserDeviceTokenAPI;
	}

	public String getGetUserByIdAPI() {
		return getUserByIdAPI;
	}

	public void setGetUserByIdAPI(String getUserByIdAPI) {
		this.getUserByIdAPI = getUserByIdAPI;
	}

	public String getElasticHost() {
		return elasticHost;
	}

	public void setElasticHost(String elasticHost) {
		this.elasticHost = elasticHost;
	}

	public int getElasticPort() {
		return elasticPort;
	}

	public void setElasticPort(int elasticPort) {
		this.elasticPort = elasticPort;
	}

	public String getElasticUsername() {
		return elasticUsername;
	}

	public void setElasticUsername(String elasticUsername) {
		this.elasticUsername = elasticUsername;
	}

	public String getElasticPassword() {
		return elasticPassword;
	}

	public void setElasticPassword(String elasticPassword) {
		this.elasticPassword = elasticPassword;
	}

	public String getFormIndex() {
		return formIndex;
	}

	public void setFormIndex(String formIndex) {
		this.formIndex = formIndex;
	}

	public String getFormDataIndex() {
		return formDataIndex;
	}

	public void setFormDataIndex(String formDataIndex) {
		this.formDataIndex = formDataIndex;
	}

	public String getProvider() {
		return provider;
	}

	public void setProvider(String provider) {
		this.provider = provider;
	}

	public String getContainerName() {
		return containerName;
	}

	public void setContainerName(String containerName) {
		this.containerName = containerName;
	}

	public String getIdentity() {
		return identity;
	}

	public void setIdentity(String identity) {
		this.identity = identity;
	}

	public String getCredential() {
		return credential;
	}

	public void setCredential(String credential) {
		this.credential = credential;
	}

	public String getSmtpHost() {
		return smtpHost;
	}

	public void setSmtpHost(String smtpHost) {
		this.smtpHost = smtpHost;
	}

	public String getSmtpAuth() {
		return smtpAuth;
	}

	public void setSmtpAuth(String smtpAuth) {
		this.smtpAuth = smtpAuth;
	}

	public String getSmtpPort() {
		return smtpPort;
	}

	public void setSmtpPort(String smtpPort) {
		this.smtpPort = smtpPort;
	}

	public String getSmtpUser() {
		return smtpUser;
	}

	public void setSmtpUser(String smtpUser) {
		this.smtpUser = smtpUser;
	}

	public String getSmtpPassword() {
		return smtpPassword;
	}

	public void setSmtpPassword(String smtpPassword) {
		this.smtpPassword = smtpPassword;
	}

	public String getSmtpEmail() {
		return smtpEmail;
	}

	public void setSmtpEmail(String smtpEmail) {
		this.smtpEmail = smtpEmail;
	}

	public String getFormStateIndex() {
		return formStateIndex;
	}

	public void setFormStateIndex(String formStateIndex) {
		this.formStateIndex = formStateIndex;
	}

	public String getFormStateMatrixIndex() {
		return formStateMatrixIndex;
	}

	public void setFormStateMatrixIndex(String formStateMatrixIndex) {
		this.formStateMatrixIndex = formStateMatrixIndex;
	}

	public String getWorkflowLogIndex() {
		return workflowLogIndex;
	}

	public void setWorkflowLogIndex(String workflowLogIndex) {
		this.workflowLogIndex = workflowLogIndex;
	}

	public String getUserServiceHost() {
		return userServiceHost;
	}

	public void setUserServiceHost(String userServiceHost) {
		this.userServiceHost = userServiceHost;
	}

	public String getGetAllUserApiPath() {
		return getAllUserApiPath;
	}

	public void setGetAllUserApiPath(String getAllUserApiPath) {
		this.getAllUserApiPath = getAllUserApiPath;
	}

	public String getActivityLogIndex() {
		return activityLogIndex;
	}

	public void setActivityLogIndex(String activityLogIndex) {
		this.activityLogIndex = activityLogIndex;
	}

	public String getSurveyKafkaTopic() {
		return surveyKafkaTopic;
	}

	public void setSurveyKafkaTopic(String surveyKafkaTopic) {
		this.surveyKafkaTopic = surveyKafkaTopic;
	}

	public String getFormIndexV2() {
		return formIndexV2;
	}

	public void setFormIndexV2(String formIndexV2) {
		this.formIndexV2 = formIndexV2;
	}

	public String getFormDataIndexV2() {
		return formDataIndexV2;
	}

	public void setFormDataIndexV2(String formDataIndexV2) {
		this.formDataIndexV2 = formDataIndexV2;
	}

	public String getMaxAllowedPage() {
		return maxAllowedPage;
	}

	public void setMaxAllowedPage(String maxAllowedPage) {
		this.maxAllowedPage = maxAllowedPage;
	}

	public String getMaxAllowedPageSize() {
		return maxAllowedPageSize;
	}

	public void setMaxAllowedPageSize(String maxAllowedPageSize) {
		this.maxAllowedPageSize = maxAllowedPageSize;
	}

	public List<String> getAllowedSearchFiltersKeys() {
		return Arrays.asList(allowedSearchFiltersKeys.split(","));
	}

	public void setAllowedSearchFiltersKeys(String allowedSearchFiltersKeys) {
		this.allowedSearchFiltersKeys = allowedSearchFiltersKeys;
	}

	public String getMaxAllowedFormFieldsSizeCreate() {
		return maxAllowedFormFieldsSizeCreate;
	}

	public void setMaxAllowedFormFieldsSizeCreate(String maxAllowedFormFieldsSize) {
		this.maxAllowedFormFieldsSizeCreate = maxAllowedFormFieldsSizeCreate;
	}

	public List<String> getBasicProfileFields() {
		return Arrays.asList(basicProfileFields.split(","));
	}

	public Map<String, String> getAllowedContextTypeMap() {
		try {
			return new ObjectMapper().readValue(allowedFieldsContextTypeMap, new TypeReference<Map<String, String>>() {});
		} catch (IOException e) {
			throw new RuntimeException("Invalid context type map JSON", e);
		}
	}

	public void setAllowedContextTypeMap(String allowedContextTypeMap) {
		this.allowedFieldsContextTypeMap = allowedContextTypeMap;
	}

    public List<String> getAllowedformContextTypeList() {
           return Arrays.asList(allowedFormContextTypeList.split(","));
    }

    public void setAllowedFormContextTypeList(String allowedFormContextTypeList) {
        this.allowedFormContextTypeList = allowedFormContextTypeList;
    }

    public int getMaxAllowedFilterListSize() {
        return maxAllowedFilterListSize;
    }

    public void setMaxAllowedFilterListSize(int maxAllowedFilterListSize) {
        this.maxAllowedFilterListSize = maxAllowedFilterListSize;
    }

    public int getMaxBulkFetchLimit() {
        return maxBulkFetchLimit;
    }

}
