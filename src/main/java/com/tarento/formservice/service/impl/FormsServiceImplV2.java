package com.tarento.formservice.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.tarento.formservice.models.*;
import com.tarento.formservice.modelsv2.*;
import com.tarento.formservice.modelsv2.FormDocument;
import com.tarento.formservice.repository.ElasticSearchRepository;
import com.tarento.formservice.service.FormsServiceV2;
import com.tarento.formservice.utils.AppConfiguration;
import com.tarento.formservice.utils.Constants;
import org.apache.commons.collections.MapUtils;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.nio.client.HttpAsyncClientBuilder;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.unit.TimeValue;
import org.elasticsearch.common.xcontent.XContentFactory;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.MultiMatchQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class FormsServiceImplV2 implements FormsServiceV2 {

    ObjectMapper objectMapper = new ObjectMapper();
    public static final Logger LOGGER = LoggerFactory.getLogger(FormsServiceImplV2.class);

    @Autowired
    AppConfiguration appConfig;

    @Autowired
    ElasticSearchRepository elasticsearchRepo;
    private RestHighLevelClient client;

    public Map<String, Object> createForm(FormRequest request, String userId) throws IOException {
        String objectId = UUID.randomUUID().toString();
        String formId = String.valueOf(System.currentTimeMillis());
        List<FieldMeta> fields = request.getFields();
        Map<String, Object> responseData = new HashMap<>();

        if (fields.size() > Integer.parseInt(appConfig.getMaxAllowedFormFieldsSize())) {
            throw new IllegalArgumentException("Maximum allowed form fields size is " + appConfig.getMaxAllowedFormFieldsSize());
        }
        // Create and index the main form document
        FormDocument formDoc = FormDocument.builder()
                .contextType(Constants.FORM)
                .formId(formId)
                .title(request.getTitle())
                .status(Constants.PUBLISH)
                .version(1F)
                .clientVersion(request.getClientVersion())
                .createdDate(new Date().getTime())
                .createdBy(userId)
                .meta(request.getMeta())
                .build();

        addAdditionalMandatoryFormFields(formDoc);
        elasticsearchRepo.writeDatatoElastic(formDoc, objectId, appConfig.getFormIndexV2());

        // Prepare bulk question documents
        BulkRequest bulkRequest = new BulkRequest();
        Gson gson = new Gson();

        for (FieldMeta field : fields) {
            String objId = UUID.randomUUID().toString();
            FieldDocument fieldDocument = FieldDocument.builder()
                    .formId(formId)
                    .contextType(field.getContextType())
                    .refApi(field.getRefApi())
                    .logicalGroupCode(field.getLogicalGroupCode())
                    .name(field.getName())
                    .fieldType(field.getFieldType())
                    .order(field.getOrder())
                    .isRequired(field.getIsRequired())
                    .notApplicable(field.getNotApplicable())
                    .sectionId(field.getSectionId())
                    .parentId(field.getParentId())
                    .hidden(field.getHidden())
                    .values(field.getValues())
                    .build();

            IndexRequest indexRequest = new IndexRequest(appConfig.getFormIndexV2())
                    .id(objId)
                    .source(gson.toJson(fieldDocument), XContentType.JSON)
                    .type(Constants.DOC_TYPE);

            bulkRequest.add(indexRequest);
        }

        // Bulk insert all question docs
        client = connectToElasticSearch();
        BulkResponse bulkResponse = client.bulk(bulkRequest, RequestOptions.DEFAULT);
        if (bulkResponse.hasFailures()) {
            LOGGER.error("Bulk indexing failed: {}", bulkResponse.buildFailureMessage());
            return null;
        }

        LOGGER.info("Form and {} fields indexed successfully.", fields.size());
        responseData.put(Constants.FORM_ID, formId);
        responseData.put("formObjectId", objectId);
        responseData.put("totalFields", fields.size());
        return responseData;
    }

    private void addAdditionalMandatoryFormFields(FormDocument newForm) {
        String jsonContent = "[{\"refApi\":\"\",\"logicalGroupCode\":\"\",\"name\":\"Course ID and Name\",\"fieldType\":\"text\",\"values\":[],\"isRequired\":true,\"order\":99,\"additionalProperties\":{},\"hidden\":true}]";
        try {
            List<FieldMeta> mandatoryFields = objectMapper.readValue(jsonContent, new TypeReference<List<Field>>() {
            });
            newForm.setMandatoryFields(mandatoryFields);
        } catch (Exception e) {
            LOGGER.error("Encountered Error : {}", e.getMessage());

        }

    }

    public Map<String, Object> updateForm(FormRequest request, String userId) throws IOException {
        String formId = request.getFormId();
        List<FieldMeta> fields = request.getFields();
        Map<String, Object> responseData = new HashMap<>();

        if (fields.size() > Integer.parseInt(appConfig.getMaxAllowedFormFieldsSize())) {
            throw new IllegalArgumentException("Maximum allowed form fields size is " + appConfig.getMaxAllowedFormFieldsSize());
        }

        Gson gson = new Gson();
        client = connectToElasticSearch();
        // 1️⃣ Fetch all existing questions for this formId
        SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2());
        searchRequest.source(new SearchSourceBuilder()
                .query(QueryBuilders.boolQuery()
                        .must(QueryBuilders.termQuery(Constants.FORM_ID, formId)))
                .size(1000) // adjust as needed
                .fetchSource(false)
        );

        SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);

        Set<String> existingQuestionIds = Arrays.stream(searchResponse.getHits().getHits())
                .filter(hit -> {
                    Map<String, Object> source = hit.getSourceAsMap();
                    // Keep the hit ONLY if contextType is NOT "form"
                    return !Constants.FORM.equalsIgnoreCase((String) source.get(Constants.CONTEXT_TYPE));
                })
                .map(SearchHit::getId)
                .collect(Collectors.toSet());

        // 2️⃣ Prepare bulk operations
        BulkRequest bulkRequest = new BulkRequest();
        Set<String> incomingQuestionIds = new HashSet<>();

        for (FieldMeta field : fields) {
            String fieldId = field.getId();

            // If no ID, generate a new UUID
            if (StringUtils.isEmpty(fieldId)) {
                fieldId = UUID.randomUUID().toString();
            }
            incomingQuestionIds.add(fieldId);

            FieldDocument fieldDocument = FieldDocument.builder()
                    .formId(formId)
                    .contextType(field.getContextType())
                    .refApi(field.getRefApi())
                    .logicalGroupCode(field.getLogicalGroupCode())
                    .name(field.getName())
                    .fieldType(field.getFieldType())
                    .order(field.getOrder())
                    .isRequired(field.getIsRequired())
                    .notApplicable(field.getNotApplicable())
                    .sectionId(field.getSectionId())
                    .parentId(field.getParentId())
                    .hidden(field.getHidden())
                    .values(field.getValues())
                    .build();

            if (existingQuestionIds.contains(fieldId)) {
                // ✅ Update existing
                Map<String, Object> docMap = gson.fromJson(gson.toJson(fieldDocument), Map.class);
                UpdateRequest updateRequest = new UpdateRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, fieldId)
                        .doc(docMap)
                        .docAsUpsert(false);
                bulkRequest.add(updateRequest);
            } else {
                // ✅ Create new
                IndexRequest indexRequest = new IndexRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, fieldId)
                        .source(gson.toJson(fieldDocument), XContentType.JSON);
                bulkRequest.add(indexRequest);
            }
        }

        // 3️⃣ Delete any stale questions
        Set<String> idsToDelete = new HashSet<>(existingQuestionIds);
        idsToDelete.removeAll(incomingQuestionIds);

        for (String idToDelete : idsToDelete) {
            DeleteRequest deleteRequest = new DeleteRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, idToDelete);
            bulkRequest.add(deleteRequest);
        }

        // 4️⃣ Execute bulk
        BulkResponse bulkResponse = client.bulk(bulkRequest, RequestOptions.DEFAULT);
        if (bulkResponse.hasFailures()) {
            LOGGER.error("Bulk operation failed: {}", bulkResponse.buildFailureMessage());
            throw new IOException("Bulk update of questions failed.");
        }

        // 5️⃣ Update the main form document
        UpdateRequest formUpdateRequest = new UpdateRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, formId)
                .doc(XContentFactory.jsonBuilder()
                        .startObject()
                        .field(Constants.TITLE, request.getTitle())
                        .field(Constants.META, request.getMeta())
                        .field(Constants.MANDATORY_FIELDS, request.getMandatoryFields())
                        .field(Constants.CLIENT_VERSION, request.getClientVersion())
                        .field(Constants.UPDATED_DATE, new Date().getTime())
                        .field(Constants.UPDATED_BY, userId)
                        .endObject())
                .docAsUpsert(false);

        client.update(formUpdateRequest, RequestOptions.DEFAULT);

        // 6️⃣ Build response
        responseData.put(Constants.FORM_ID, formId);
        responseData.put("createdOrUpdatedFieldsCount", incomingQuestionIds.size());
        responseData.put("deletedFieldsCount", idsToDelete.size());
        responseData.put("message", "Form updated successfully.");

        LOGGER.info("Form {} updated: {} created/updated, {} deleted.",
                formId, incomingQuestionIds.size(), idsToDelete.size());

        return responseData;
    }


    private RestHighLevelClient connectToElasticSearch() {
        final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
        credentialsProvider.setCredentials(AuthScope.ANY,
                new UsernamePasswordCredentials(appConfig.getElasticUsername(), appConfig.getElasticPassword()));

        RestClientBuilder.HttpClientConfigCallback httpClientConfigCallback = new RestClientBuilder.HttpClientConfigCallback() {
            @Override
            public HttpAsyncClientBuilder customizeHttpClient(HttpAsyncClientBuilder httpClientBuilder) {
                return httpClientBuilder.setDefaultCredentialsProvider(credentialsProvider);
            }
        };
        return new RestHighLevelClient(
                RestClient.builder(new HttpHost(appConfig.getElasticHostName(), appConfig.getElasticPort())));
    }

    public Map<String, Object> getFormById(String formId) {
        Map<String, Object> responseData = new HashMap<>();
        Map<String, Object> data = new LinkedHashMap<>();
        try {
            SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2());

            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.termQuery(Constants.FORM_ID, formId));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(1000);

            searchRequest.source(sourceBuilder);

            SearchResponse response = elasticsearchRepo.executeSearchRequest(searchRequest);

            Map<String, Object> formMetadata = null;
            List<Map<String, Object>> fields = new ArrayList<>();

            for (SearchHit hit : response.getHits()) {
                Map<String, Object> source = hit.getSourceAsMap();
                String contextType = (String) source.get(Constants.CONTEXT_TYPE);

                if (Constants.FORM.equals(contextType)) {
                    formMetadata = new HashMap<>(source);
                    formMetadata.put(Constants.ID, hit.getId());
                } else {
                    Map<String, Object> field = new HashMap<>(source);
                    field.put(Constants.ID, hit.getId());
                    fields.add(field);
                }
            }

            if (formMetadata == null) {
                responseData.put(Constants.STATUS, "success");
                responseData.put("message", "Form not found for formId: " + formId);
                return responseData;
            }

            // Sort questions
            List<Map<String, Object>> sortedFields = fields.stream()
                    .sorted(Comparator.comparingInt(f -> (Integer) f.getOrDefault("order", 0)))
                    .collect(Collectors.toList());
            data.put(Constants.FORM_ID, formMetadata.get(Constants.FORM_ID));
            data.put(Constants.ID, formMetadata.get(Constants.ID));
            data.put(Constants.TITLE, formMetadata.get(Constants.TITLE));
            data.put(Constants.STATUS, formMetadata.get(Constants.STATUS));
            data.put(Constants.VERSION, formMetadata.get(Constants.VERSION));
            data.put(Constants.CLIENT_VERSION, formMetadata.getOrDefault(Constants.CLIENT_VERSION, 1.0));
            data.put(Constants.CREATED_BY, formMetadata.get(Constants.CREATED_BY));
            data.put(Constants.UPDATED_BY, formMetadata.get(Constants.UPDATED_BY));
            data.put(Constants.CREATED_DATE, formMetadata.get(Constants.CREATED_DATE));
            data.put(Constants.UPDATED_DATE, formMetadata.get(Constants.UPDATED_DATE));
            data.put(Constants.FIELDS, sortedFields);
            data.put(Constants.MANDATORY_FIELDS, formMetadata.getOrDefault(Constants.MANDATORY_FIELDS, Collections.emptyList()));
            data.put(Constants.META, formMetadata.getOrDefault(Constants.META, Collections.emptyList()));

            responseData.put(Constants.STATUS, "success");
            responseData.put("message", "Form fetched successfully.");
            responseData.put(Constants.DATA, data);


            return responseData;

        } catch (Exception e) {
            LOGGER.error("Error fetching form by id {}: {}", formId, e.getMessage(), e);
            responseData.put("status", "failure");
            responseData.put("message", "An error occurred while fetching the form: " + e.getMessage());
            return responseData;
        }
    }

    public Map<String, Object> searchForms(SearchCriteria criteria) {
        Map<String, Object> response = new HashMap<>();
        RestHighLevelClient client = null;

        try {
            if (criteria == null) {
                throw new IllegalArgumentException("SearchCriteria cannot be null");
            }
            if (appConfig == null || appConfig.getFormIndexV2() == null) {
                throw new IllegalStateException("Elasticsearch configuration is missing");
            }

            client = connectToElasticSearch();

            // Step 1: Build query for forms (contextType = form)
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery(Constants.CONTEXT_TYPE, Constants.FORM));

            // If "query" text is provided
            if (criteria.getQuery() != null && !criteria.getQuery().trim().isEmpty()) {
                queryBuilder.must(QueryBuilders.multiMatchQuery(criteria.getQuery())
                        .field(Constants.TITLE)
                        .type(MultiMatchQueryBuilder.Type.BEST_FIELDS));
            }

            // Apply filters
            if (criteria.getFilters() != null && !criteria.getFilters().isEmpty()) {
                for (Map.Entry<String, Object> entry : criteria.getFilters().entrySet()) {
                    if (entry.getValue() instanceof String) {
                        String value = (String) entry.getValue();
                        if (value.contains("*")) {
                            queryBuilder.must(QueryBuilders.wildcardQuery(entry.getKey(), value));
                        } else {
                            queryBuilder.must(QueryBuilders.termQuery(entry.getKey(), value));
                        }
                    } else {
                        queryBuilder.must(QueryBuilders.termQuery(entry.getKey(), entry.getValue()));
                    }
                }
            }

            // Enforce pagination constraints
            int page = (criteria.getPage() != null && criteria.getPage() >= 0) ? criteria.getPage() : 0;
            if (page > Integer.parseInt(appConfig.getMaxAllowedPage())) {
                throw new IllegalArgumentException("Maximum allowed page number is " + appConfig.getMaxAllowedPage());
            }
            int size = (criteria.getSize() != null && criteria.getSize() > 0) ? criteria.getSize() : 10;
            if (size > Integer.parseInt(appConfig.getMaxAllowedPageSize())) {
                throw new IllegalArgumentException("Maximum allowed page size is " + appConfig.getMaxAllowedPageSize());
            }
            int from = page * size;

            SortOrder sortOrder = Constants.DESC.equalsIgnoreCase(criteria.getSortOrder()) ? SortOrder.DESC : SortOrder.ASC;

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(queryBuilder)
                    .from(from)
                    .size(size)
                    .timeout(new TimeValue(30, TimeUnit.SECONDS));

            // _source filtering
            if (criteria.getFields() != null && !criteria.getFields().isEmpty()) {
                List<String> formFields = criteria.getFields().stream()
                        .filter(f -> !Constants.FIELDS.equals(f))
                        .collect(Collectors.toList());
                if (!formFields.isEmpty()) {
                    sourceBuilder.fetchSource(formFields.toArray(new String[0]), null);
                }
            }

            if (criteria.getSortBy() != null && !criteria.getSortBy().isEmpty()) {
                sourceBuilder.sort(criteria.getSortBy(), sortOrder);
            }

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2())
                    .source(sourceBuilder);

            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);

            // Collect form metadata
            List<Map<String, Object>> forms = new ArrayList<>();
            Set<String> formIds = new HashSet<>();

            for (SearchHit hit : searchResponse.getHits().getHits()) {
                Map<String, Object> formMetadata = hit.getSourceAsMap();
                Map<String, Object> formResponse = new LinkedHashMap<>(formMetadata);
                formResponse.put(Constants.ID, hit.getId());

                formIds.add(formMetadata.get(Constants.FORM_ID).toString());
                forms.add(formResponse);
            }

            // Determine whether fields are requested
            boolean includeFields = criteria.getFields() == null || criteria.getFields().contains(Constants.FIELDS);

            // If fields are required, fetch all in batch
            Map<String, List<Map<String, Object>>> formFieldsMap = Collections.emptyMap();
            if (includeFields && !formIds.isEmpty()) {
                formFieldsMap = fetchAllFieldsForForms(client, formIds);
            }

            // Merge fields into forms
            List<Map<String, Object>> finalResults = new ArrayList<>();
            for (Map<String, Object> form : forms) {
                if (includeFields) {
                    String formId = form.get(Constants.FORM_ID).toString();
                    List<Map<String, Object>> fields = formFieldsMap.getOrDefault(formId, Collections.emptyList());
                    form.put(Constants.FIELDS, fields);
                }
                finalResults.add(form);
            }

            response.put(Constants.COUNT, searchResponse.getHits().getTotalHits());
            response.put(Constants.DATA, finalResults);
            return response;

        } catch (Exception e) {
            LOGGER.error("Error while fetching forms", e);
            throw new RuntimeException("Error during Elasticsearch search: " + e.getMessage(), e);
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (IOException ioe) {
                    LOGGER.warn("Error closing Elasticsearch client", ioe);
                }
            }
        }
    }

    /**
     * Fetch all fields for a set of formIds in a single query.
     */
    private Map<String, List<Map<String, Object>>> fetchAllFieldsForForms(RestHighLevelClient client, Set<String> formIds) throws IOException {
        BoolQueryBuilder query = QueryBuilders.boolQuery()
                .must(QueryBuilders.termsQuery(Constants.FORM_ID, formIds))
                .mustNot(QueryBuilders.termQuery(Constants.CONTEXT_TYPE, Constants.FORM));

        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                .query(query)
                .size(10000)
                .sort(Constants.ORDER, SortOrder.ASC);

        SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2())
                .source(sourceBuilder);

        SearchResponse response = client.search(searchRequest, RequestOptions.DEFAULT);

        Map<String, List<Map<String, Object>>> formFieldsMap = new HashMap<>();
        for (SearchHit hit : response.getHits()) {
            Map<String, Object> field = hit.getSourceAsMap();
            field.put(Constants.ID, hit.getId());

            String formId = field.get(Constants.FORM_ID).toString();
            formFieldsMap.computeIfAbsent(formId, k -> new ArrayList<>()).add(field);
        }
        return formFieldsMap;
    }

    public Map<String, Object> submitForm(FormSubmissionRequest request, String userId) {
        Map<String, Object> responseMap = new HashMap<>();

        try {
            // 1️⃣ Determine status: use provided or default to SUBMITTED
            String status = StringUtils.isEmpty(request.getStatus())
                    ? "SUBMITTED" : request.getStatus().toUpperCase();

            // 2️⃣ Get Elasticsearch client
            RestHighLevelClient client = connectToElasticSearch();

            // 3️⃣ Build the form submission document
            FormSubmissionDocument submission = FormSubmissionDocument.builder()
                    .formId(request.getFormId())
                    .version(request.getVersion())
                    .status(status)
                    .createdBy(userId)
                    .createdDate(new Date())
                    .responses(request.getResponses())
                    .submissionMeta(buildSubmissionMeta(request))
                    .build();

            // 4️⃣ Serialize to JSON
            ObjectMapper mapper = new ObjectMapper();
            String json = mapper.writeValueAsString(submission);

            // 5️⃣ Prepare and execute IndexRequest
            String docId = null;
            Map<String, Object> existingSubmission = isFormSubmissionExist(request.getFormId(), userId);
            if (MapUtils.isNotEmpty(existingSubmission)) {
                docId = existingSubmission.get(Constants.DOC_ID).toString();
            } else {
                docId = UUID.randomUUID().toString();
            }
            IndexRequest indexRequest = new IndexRequest(appConfig.getFormDataIndexV2(), Constants.DOC_TYPE, docId)
                    .source(json, XContentType.JSON);

            IndexResponse esResponse = client.index(indexRequest, RequestOptions.DEFAULT);

            // 6️⃣ Return response
            responseMap.put(Constants.STATUS, "success");
            responseMap.put("message", "Form submitted successfully");
            responseMap.put("documentId", esResponse.getId());
            responseMap.put(Constants.FORM_ID, request.getFormId());
            responseMap.put("savedStatus", status);
            responseMap.put("responsesCount", request.getResponses() != null ? request.getResponses().size() : 0);

            LOGGER.info("Form submission [{}] saved successfully. Doc ID: {}", request.getFormId(), esResponse.getId());
            return responseMap;

        } catch (Exception e) {
            LOGGER.error("Error while submitting form: {}", e.getMessage(), e);
            responseMap.put("status", "failure");
            responseMap.put("message", "Error while submitting form: " + e.getMessage());
            return responseMap;
        }
    }

    private Map<String, Object> buildSubmissionMeta(FormSubmissionRequest request) {
        Map<String, Object> metaMap = new HashMap<>();

        // Add meta key-values
        if (request.getMeta() != null) {
            for (Meta meta : request.getMeta()) {
                if (meta.getKey() != null && !meta.getKey().isEmpty()) {
                    metaMap.put(meta.getKey(), meta.getValue());
                }
            }
        }

        // Optionally add infoObject if you want
        if (request.getInfoObject() != null) {
            metaMap.put("infoObject", request.getInfoObject());
        }

        return metaMap;
    }

    public Map<String, Object> getUserSavedForm(String formId, String status, String userId) {
        Map<String, Object> response = new HashMap<>();
        RestHighLevelClient client = null;

        try {
            client = connectToElasticSearch();

            // 🔍 Build query
            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                    .must(QueryBuilders.termQuery(Constants.CREATED_BY, userId))
                    .must(QueryBuilders.termQuery(Constants.STATUS, status));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(1)
                    .sort(Constants.CREATED_DATE, SortOrder.DESC);

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                    .source(sourceBuilder);

            // 🔍 Execute search
            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
            SearchHits hits = searchResponse.getHits();

            if (hits.getTotalHits() == 0) {
                response.put(Constants.STATUS, "success");
                response.put(Constants.DATA, new HashMap<>());
                return response;
            }

            SearchHit hit = hits.getAt(0);
            String json = hit.getSourceAsString();
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> data = mapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });

            response.put(Constants.STATUS, "success");
            response.put(Constants.DATA, data);
            return response;

        } catch (Exception e) {
            LOGGER.error("Error fetching saved form for formId [{}] and user [{}]: {}", formId, userId, e.getMessage(), e);
            response.put("status", "failure");
            response.put("message", "Error fetching saved form: " + e.getMessage());
            return response;
        }
    }

    public Map<String, Object> getAllApplications(String formId) {
        Map<String, Object> response = new HashMap<>();
        RestHighLevelClient client = null;

        try {
            client = connectToElasticSearch();

            // 🔍 Build query
            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                    .must(QueryBuilders.termQuery(Constants.STATUS, "SUBMITTED"));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(1000)
                    .sort(Constants.CREATED_DATE, SortOrder.DESC);

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                    .source(sourceBuilder);

            // Execute search
            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
            SearchHits hits = searchResponse.getHits();

            if (hits.getTotalHits() == 0) {
                response.put(Constants.STATUS, "success");
                response.put(Constants.DATA, new HashMap<>());
                return response;
            }

            List<Map<String, Object>> resultListMap = new ArrayList<>();
            for (SearchHit hit : hits.getHits()) {
                Map<String, Object> source = hit.getSourceAsMap();
                resultListMap.add(source);

            }

            response.put(Constants.STATUS, "success");
            response.put(Constants.DATA, resultListMap);
            return response;

        } catch (Exception e) {
            LOGGER.error("Error fetching saved form for formId [{}] and user [{}]: {}", formId, e.getMessage(), e);
            response.put("status", "failure");
            response.put("message", "Error fetching saved form: " + e.getMessage());
            return response;
        }
    }

    public Map<String, Object> searchUserFeedbackForms(SearchCriteria criteria) {
        Map<String, Object> response = new HashMap<>();
        RestHighLevelClient client = null;

        try {
            if (criteria == null) {
                throw new IllegalArgumentException("SearchCriteria cannot be null");
            }
            if (appConfig == null || appConfig.getFormDataIndexV2() == null) {
                throw new IllegalStateException("Elasticsearch configuration is missing");
            }

            client = connectToElasticSearch();

            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();

            // Filters
            if (criteria.getFilters() != null && !criteria.getFilters().isEmpty()) {
                for (Map.Entry<String, Object> entry : criteria.getFilters().entrySet()) {
                    if (entry.getValue() instanceof String) {
                        String value = (String) entry.getValue();
                        if (value.contains("*")) {
                            queryBuilder.must(QueryBuilders.wildcardQuery(entry.getKey(), value));
                        } else {
                            queryBuilder.must(QueryBuilders.termQuery(entry.getKey(), value));
                        }
                    } else {
                        queryBuilder.must(QueryBuilders.termQuery(entry.getKey(), entry.getValue()));
                    }
                }
            }

            // Pagination
            int page = (criteria.getPage() != null && criteria.getPage() >= 0) ? criteria.getPage() : 0;
            if (page > Integer.parseInt(appConfig.getMaxAllowedPage())) {
                throw new IllegalArgumentException("Maximum page number exceeded (max = 10,000).");
            }

            int size = (criteria.getSize() != null && criteria.getSize() > 0) ? criteria.getSize() : 20;
            if (size > Integer.parseInt(appConfig.getMaxAllowedPageSize())) {
                throw new IllegalArgumentException("Maximum page size exceeded (max = 100).");
            }

            int from = page * size;

            // Sorting
            SortOrder sortOrder = "DESC".equalsIgnoreCase(criteria.getSortOrder()) ? SortOrder.DESC : SortOrder.ASC;

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(queryBuilder)
                    .from(from)
                    .size(size)
                    .timeout(new TimeValue(5, TimeUnit.SECONDS)); // ⏳ Add timeout

            if (criteria.getSortBy() != null && !criteria.getSortBy().isEmpty()) {
                sourceBuilder.sort(criteria.getSortBy(), sortOrder);
            }

            // Source filtering if needed
            if (criteria.getFields() != null && !criteria.getFields().isEmpty()) {
                sourceBuilder.fetchSource(criteria.getFields().toArray(new String[0]), null);
            }

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                    .source(sourceBuilder);

            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
            SearchHits hits = searchResponse.getHits();

            List<Map<String, Object>> records = new ArrayList<>();
            for (SearchHit hit : hits.getHits()) {
                records.add(hit.getSourceAsMap());
            }

            long totalHits = hits.getTotalHits();
            response.put(Constants.COUNT, totalHits);
            response.put(Constants.DATA, records);

            return response;

        } catch (Exception e) {
            LOGGER.error("Error while fetching the records", e);
            throw new RuntimeException("Error during Elasticsearch search: " + e.getMessage(), e);
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (IOException ioe) {
                    LOGGER.warn("Error closing Elasticsearch client", ioe);
                }
            }
        }
    }

    private Map<String, Object> isFormSubmissionExist(String formId, String userId) {
        RestHighLevelClient client = null;

        try {
            client = connectToElasticSearch();

            // 🔍 Build query
            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                    .must(QueryBuilders.termQuery(Constants.CREATED_BY, userId));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(1)
                    .sort(Constants.CREATED_DATE, SortOrder.DESC);

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                    .source(sourceBuilder);

            // 🔍 Execute search
            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
            SearchHits hits = searchResponse.getHits();

            if (hits.getTotalHits() == 0) {
                return null;
            }

            SearchHit hit = hits.getAt(0);
            String docId = hit.getId();
            String json = hit.getSourceAsString();
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> response = mapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });

            response.put(Constants.DOC_ID, docId);
            return response;

        } catch (Exception e) {
            LOGGER.error("Error fetching saved form for formId [{}] and user [{}]: {}", formId, userId, e.getMessage(), e);
            throw new RuntimeException("Error fetching user form submission record: " + e.getMessage(), e);
        }
    }

}
