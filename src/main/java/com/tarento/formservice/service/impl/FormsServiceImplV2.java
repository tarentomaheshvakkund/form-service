package com.tarento.formservice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import com.tarento.formservice.model.IncomingData;
import com.tarento.formservice.models.*;
import com.tarento.formservice.modelsv2.*;
import com.tarento.formservice.modelsv2.FormDocument;
import com.tarento.formservice.repository.ElasticSearchRepository;
import com.tarento.formservice.service.FormsServiceV2;
import com.tarento.formservice.service.UtilityService;
import com.tarento.formservice.utils.*;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.elasticsearch.ElasticsearchException;
import org.elasticsearch.action.bulk.BulkItemResponse;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.delete.DeleteResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.unit.Fuzziness;
import org.elasticsearch.common.unit.TimeValue;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.MultiMatchQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.elasticsearch.search.aggregations.metrics.tophits.ParsedTopHits;
import org.elasticsearch.search.aggregations.metrics.tophits.TopHitsAggregationBuilder;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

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

    @Autowired
    private RestHighLevelClient client;

    @Autowired
    private ValidationServiceV2 validationService;

    @Autowired
    private UtilityService utilityService;

    public ApiResponse createForm(FormRequest request, String userId) {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.createForm", "2.0");
        Map<String, Object> data = new HashMap<>();
        String formObjectId = UUID.randomUUID().toString();
        String formId = String.valueOf(System.currentTimeMillis());
        List<FieldMeta> fields = request.getFields();

        try {
            String requestContextType = request.getContextType();
            LOGGER.info("Starting createForm for formId={} by userId={}", formId, userId);
            String validation = validationService.validateCreateForm(request, userId, requestContextType);
            if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
                LOGGER.warn("Validation failed for formCreation by userId {}: {}", userId, validation);
                ProjectUtil.errorResponse(response, validation, HttpStatus.BAD_REQUEST);
                return response;
            }
            validationService.validateFormStatus(request);

            if (CollectionUtils.isNotEmpty(fields) && fields.size() > Integer.parseInt(appConfig.getMaxAllowedFormFieldsSizeCreate())) {
                LOGGER.warn("Form field size exceeded. Max allowed: {}, Provided: {}", appConfig.getMaxAllowedFormFieldsSizeCreate(), fields.size());
                ProjectUtil.errorResponse(response, "Maximum allowed form fields size is " + appConfig.getMaxAllowedFormFieldsSizeCreate(), HttpStatus.BAD_REQUEST);
                return response;
            }

            // Create and index the main form document
            FormDocument formDoc = buildFormDoc(request, formId, userId, requestContextType);
            if (!Constants.ASSIGNMENT.equals(requestContextType)) {
                addAdditionalMandatoryFormFields(formDoc);
            }
            Boolean formSaveResponse = elasticsearchRepo.writeDatatoElastic(formDoc, formObjectId, appConfig.getFormIndexV2());
            if (Boolean.FALSE.equals(formSaveResponse)) {
                LOGGER.error("Error while saving the form metadata");
                ProjectUtil.errorResponse(response, "Error while saving the form metadata", HttpStatus.INTERNAL_SERVER_ERROR);
                return response;
            }

           if (CollectionUtils.isNotEmpty(fields)) {
               // Prepare bulk question documents
               BulkRequest bulkRequest = new BulkRequest();
               Gson gson = new Gson();
               addFieldDocumentsToBulkRequest(fields, formId, bulkRequest, gson);
               // Bulk insert all question docs
               BulkResponse bulkResponse = client.bulk(bulkRequest, RequestOptions.DEFAULT);
               if (bulkResponse.hasFailures()) {
                   LOGGER.error("Bulk indexing failed: {}", bulkResponse.buildFailureMessage());
                   // Collect IDs of successfully indexed field docs
                   List<String> successfullyIndexedFieldIds = new ArrayList<>();
                   for (BulkItemResponse itemResponse : bulkResponse.getItems()) {
                       if (!itemResponse.isFailed()) {
                           successfullyIndexedFieldIds.add(itemResponse.getId());
                       }
                   }
                   // Roll back form and successfully indexed fields
                   rollbackFormAndFields(appConfig.getFormIndexV2(), formObjectId, successfullyIndexedFieldIds, client);
                   LOGGER.info("Rollback completed for formId: {}", formId);
                   ProjectUtil.errorResponse(response, "Error while saving the form fields to DB. Partial data was removed.", HttpStatus.INTERNAL_SERVER_ERROR);
                   return response;
               }
           }

            LOGGER.info("Form created successfully with ID: {} ", formId);
            data.put(Constants.FORM_ID, formId);
            data.put(Constants.FORM_OBJECT_ID, formObjectId);
            if (CollectionUtils.isNotEmpty(fields)) {
                data.put(Constants.TOTAL_FIELDS, fields.size());
            }

            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put(Constants.RESPONSE, data);
            response.setResponse(responseMap);
            return response;

        } catch (IllegalArgumentException e) {
            LOGGER.error("Validation error while creating form: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, e.getMessage(), HttpStatus.BAD_REQUEST);
            return response;

        } catch (ElasticsearchException e) {
            LOGGER.error("Elasticsearch error while creating form: {}", e.getDetailedMessage(), e);
            ProjectUtil.errorResponse(response, "Elasticsearch error: " + e.getDetailedMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return response;

        } catch (Exception e) {
            LOGGER.error("Unexpected error while creating form: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Unexpected error: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return response;

        }
    }

    private String getFieldContextType(FieldMeta field) {
        Map<String, String> fieldContextTypeMap = appConfig.getAllowedContextTypeMap();
        return fieldContextTypeMap.get(field.getFieldType());
    }

    private FormDocument buildFormDoc(FormRequest request, String formId, String userId, String requestContextType) {
        String contextType = !StringUtils.isEmpty(requestContextType)
                ? requestContextType
                : Constants.FORM;
        return FormDocument.builder()
                .contextType(contextType)
                .formId(formId)
                .title(request.getTitle())
                .status(Constants.PUBLISH)
                .version(1F)
                .clientVersion(request.getClientVersion())
                .createdDate(System.currentTimeMillis())
                .createdBy(userId)
                .meta(request.getMeta())
                .additionalProperties(request.getAdditionalProperties())
                .build();
    }

    private void addFieldDocumentsToBulkRequest(List<FieldMeta> fields, String formId, BulkRequest bulkRequest, Gson gson) throws JsonProcessingException {
        for (FieldMeta field : fields) {
            String objId = UUID.randomUUID().toString();

            FieldDocument fieldDocument = FieldDocument.builder()
                    .formId(formId)
                    .contextType(getFieldContextType(field))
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
                    .additionalProperties(field.getAdditionalProperties())
                    .build();

            String json = objectMapper.writeValueAsString(fieldDocument);

            IndexRequest indexRequest = new IndexRequest(appConfig.getFormIndexV2())
                    .id(objId)
                    .source(json, XContentType.JSON)
                    .type(Constants.DOC_TYPE);

            bulkRequest.add(indexRequest);
        }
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

    private void rollbackFormAndFields(String formIndex, String formObjectId, List<String> fieldIds, RestHighLevelClient client) {
        // Bulk delete field documents
        if (fieldIds != null && !fieldIds.isEmpty()) {
            BulkRequest bulkDeleteRequest = new BulkRequest();
            for (String fieldId : fieldIds) {
                DeleteRequest deleteFieldRequest = new DeleteRequest()
                        .index(formIndex)
                        .id(fieldId)
                        .type(Constants.DOC_TYPE);
                bulkDeleteRequest.add(deleteFieldRequest);
            }
            try {
                BulkResponse bulkDeleteResponse = client.bulk(bulkDeleteRequest, RequestOptions.DEFAULT);
                if (bulkDeleteResponse.hasFailures()) {
                    LOGGER.error("Some field documents failed to delete during rollback: {}", bulkDeleteResponse.buildFailureMessage());
                } else {
                    LOGGER.info("Successfully deleted {} field documents during rollback.", fieldIds.size());
                }
            } catch (Exception ex) {
                LOGGER.error("Error during bulk deletion of field documents: {}", ex.getMessage(), ex);
            }
        }

        // Delete the form document
        try {
            DeleteRequest deleteFormRequest = new DeleteRequest()
                    .index(formIndex)
                    .id(formObjectId)
                    .type(Constants.DOC_TYPE);
            DeleteResponse deleteFormResponse = client.delete(deleteFormRequest, RequestOptions.DEFAULT);
            LOGGER.info("Deleted form document with id {} during rollback. Result: {}", formObjectId, deleteFormResponse.getResult());
        } catch (Exception ex) {
            LOGGER.error("Failed to delete form document with id {} during rollback: {}", formObjectId, ex.getMessage());
        }
    }


    public ApiResponse updateForm(FormRequest request, String userId) throws IOException {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.updateForm", "2.0");
        String formId = request.getFormId();
        String formObjectId = request.getId();
        List<FieldMeta> fields = request.getFields();
        Map<String, Object> data = new HashMap<>();
        int createdFieldsCount = 0;
        int updatedFieldsCount = 0;

        try {
            LOGGER.info("Starting updateForm for formId={} by userId={}", formId, userId);
            String validation = validationService.validateUpdateForm(request, userId);
            if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
                LOGGER.warn("Validation failed for updateForm for formId={} by userId={}: {}", formId, userId, validation);
                ProjectUtil.errorResponse(response, validation, HttpStatus.BAD_REQUEST);
                return response;
            }
            validationService.validateFormStatus(request);

            if (fields.size() > Integer.parseInt(appConfig.getMaxAllowedFormFieldsSizeCreate())) {
                LOGGER.warn("Field size {} exceeds max allowed {} for formId={}", fields.size(), appConfig.getMaxAllowedFormFieldsSizeCreate(), formId);
                ProjectUtil.errorResponse(response, "Maximum allowed form fields size is " + appConfig.getMaxAllowedFormFieldsSizeCreate(), HttpStatus.BAD_REQUEST);
                return response;
            }

            // 1️⃣ Fetch all existing questions for this formId
            SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2());
            searchRequest.source(new SearchSourceBuilder()
                    .query(QueryBuilders.boolQuery()
                            .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                            .mustNot(QueryBuilders.termQuery(Constants.CONTEXT_TYPE, Constants.FORM)))
                    .size(Integer.parseInt(appConfig.getMaxAllowedFormFieldsSizeSearch())) // adjust as needed
                    .fetchSource(false)
            );

            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);

            Set<String> existingQuestionIds = Arrays.stream(searchResponse.getHits().getHits())
                    .map(SearchHit::getId)
                    .collect(Collectors.toSet());
            LOGGER.info("Found existing fields IDs {} for the form: {}", existingQuestionIds, formId);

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
                        .contextType(getFieldContextType(field))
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
                        .additionalProperties(field.getAdditionalProperties())
                        .build();

                Map<String, Object> docMap = objectMapper.convertValue(fieldDocument, new TypeReference<Map<String, Object>>() {
                });
                if (existingQuestionIds.contains(fieldId)) {
                    // ✅ Update existing
                    UpdateRequest updateRequest = new UpdateRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, fieldId)
                            .doc(docMap)
                            .docAsUpsert(false);
                    bulkRequest.add(updateRequest);
                    updatedFieldsCount++;
                } else {
                    // ✅ Create new
                    IndexRequest indexRequest = new IndexRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, fieldId)
                            .source(docMap);
                    bulkRequest.add(indexRequest);
                    createdFieldsCount++;
                }
            }

            // 3️⃣ Delete any stale questions
            Set<String> idsToDelete = new HashSet<>(existingQuestionIds);
            idsToDelete.removeAll(incomingQuestionIds);

            LOGGER.info("Preparing {} deletions for stale fields in formId={}", idsToDelete.size(), formId);
            for (String idToDelete : idsToDelete) {
                DeleteRequest deleteRequest = new DeleteRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, idToDelete);
                bulkRequest.add(deleteRequest);
            }

            // 4️⃣ Execute bulk
            BulkResponse bulkResponse = client.bulk(bulkRequest, RequestOptions.DEFAULT);
            if (bulkResponse.hasFailures()) {
                LOGGER.error("Bulk operation failed: {}", bulkResponse.buildFailureMessage());
                ProjectUtil.errorResponse(response, "Bulk operation failed: " + bulkResponse.buildFailureMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
                return response;
            }

            LOGGER.info("Bulk operation completed successfully: {} created, {} updated, {} deleted for formId={}",
                    createdFieldsCount, updatedFieldsCount, idsToDelete.size(), formId);
            // 1️⃣ Create a Map representing the fields you want to update
            Map<String, Object> updateFields = new HashMap<>();
            updateFields.put(Constants.TITLE, request.getTitle());
            updateFields.put(Constants.META, request.getMeta());
            if (!CollectionUtils.isEmpty(request.getMandatoryFields())) {
                updateFields.put(Constants.MANDATORY_FIELDS, request.getMandatoryFields());
            }
            updateFields.put(Constants.CLIENT_VERSION, request.getClientVersion());
            updateFields.put(Constants.UPDATED_DATE, new Date().getTime());
            updateFields.put(Constants.UPDATED_BY, userId);

            // 2️⃣ Serialize to JSON string
            String json = objectMapper.writeValueAsString(updateFields);

            // 3️⃣ Build the UpdateRequest using JSON source
            UpdateRequest formUpdateRequest = new UpdateRequest(appConfig.getFormIndexV2(), Constants.DOC_TYPE, formObjectId)
                    .doc(json, XContentType.JSON)
                    .docAsUpsert(false);

            // 4️⃣ Execute the update
            client.update(formUpdateRequest, RequestOptions.DEFAULT);
            LOGGER.info("Form metadata updated successfully for formId={}", formId);

            // 6️⃣ Build response
            data.put(Constants.FORM_ID, formId);
            data.put(Constants.CREATED_FIELDS_COUNT, createdFieldsCount);
            data.put(Constants.UPDATED_FIELDS_COUNT, updatedFieldsCount);
            data.put(Constants.DELETED_FIELDS_COUNT, idsToDelete.size());
            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put(Constants.RESPONSE, data);
            response.setResponse(responseMap);

            LOGGER.info("Form {} updated: {} created/updated, {} deleted.",
                    formId, incomingQuestionIds.size(), idsToDelete.size());

            return response;
        } catch (Exception e) {
            LOGGER.error("Unexpected error while updating form: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Unexpected error: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    public ApiResponse getFormById(String formId) {
        ApiResponse apiResponse = ProjectUtil.createDefaultResponse("api.getFormById", "2.0");
        Map<String, Object> data = new LinkedHashMap<>();
        try {
            if (isInvalid(formId)) {
                ProjectUtil.errorResponse(apiResponse, Constants.ResponseMessages.FORM_ID_MISSING, HttpStatus.OK);
                return apiResponse;
            }
            SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2());

            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.termQuery(Constants.FORM_ID, formId));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(Integer.parseInt(appConfig.getMaxAllowedFormFieldsSizeSearch()));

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
                    // Flatten additionalProperties
                    Object additionalPropsObj = field.remove("additionalProperties");
                    if (additionalPropsObj instanceof Map) {
                        Map<String, Object> additionalProps = (Map<String, Object>) additionalPropsObj;
                        field.putAll(additionalProps);
                    }

                    fields.add(field);
                }
            }

            if (formMetadata == null) {
                LOGGER.warn("No form found for formId={}", formId);
                ProjectUtil.errorResponse(apiResponse, "Form not found for formId: " + formId, HttpStatus.OK);
                return apiResponse;
            }

            // ✅ Flatten mandatoryFields
            List<Map<String, Object>> rawMandatoryFields =
                    (List<Map<String, Object>>) formMetadata.getOrDefault(Constants.MANDATORY_FIELDS, Collections.emptyList());
            List<Map<String, Object>> flattenedMandatoryFields = new ArrayList<>();

            for (Map<String, Object> field : rawMandatoryFields) {
                Map<String, Object> flatField = new HashMap<>(field);

                Object additionalPropsObj = flatField.remove("additionalProperties");
                if (additionalPropsObj instanceof Map) {
                    Map<String, Object> additionalProps = (Map<String, Object>) additionalPropsObj;
                    flatField.putAll(additionalProps);
                }

                flattenedMandatoryFields.add(flatField);
            }

            // ✅ Sort fields by `order`
            List<Map<String, Object>> sortedFields = fields.stream()
                    .sorted(Comparator.comparingInt(field -> {
                        Object orderObj = field.get(Constants.ORDER);
                        return (orderObj instanceof Number) ? ((Number) orderObj).intValue() : 0;
                    }))
                    .collect(Collectors.toList());

            // ✅ Construct response data
            data.put(Constants.FORM_ID, formMetadata.get(Constants.FORM_ID));
            data.put(Constants.ID, formMetadata.get(Constants.ID));
            data.put(Constants.CONTEXT_TYPE, formMetadata.get(Constants.CONTEXT_TYPE));
            data.put(Constants.TITLE, formMetadata.get(Constants.TITLE));
            data.put(Constants.STATUS, formMetadata.get(Constants.STATUS));
            data.put(Constants.VERSION, formMetadata.get(Constants.VERSION));
            data.put(Constants.CLIENT_VERSION, formMetadata.getOrDefault(Constants.CLIENT_VERSION, 1.0));
            data.put(Constants.CREATED_BY, formMetadata.get(Constants.CREATED_BY));
            data.put(Constants.UPDATED_BY, formMetadata.get(Constants.UPDATED_BY));
            data.put(Constants.CREATED_DATE, formMetadata.get(Constants.CREATED_DATE));
            data.put(Constants.UPDATED_DATE, formMetadata.get(Constants.UPDATED_DATE));
            data.put(Constants.FIELDS, sortedFields);
            data.put(Constants.MANDATORY_FIELDS, flattenedMandatoryFields);
            data.put(Constants.META, formMetadata.getOrDefault(Constants.META, Collections.emptyList()));

            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put(Constants.RESPONSE, data);
            apiResponse.setResponse(responseMap);
            return apiResponse;

        } catch (Exception e) {
            LOGGER.error("Error fetching form by id {}: {}", formId, e.getMessage(), e);
            ProjectUtil.errorResponse(apiResponse, "An error occurred while fetching the form: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return apiResponse;
        }
    }

    public ApiResponse searchForms(SearchCriteria criteria) {

        ApiResponse apiResponse = ProjectUtil.createDefaultResponse("api.search", "2.0");
        try {
            LOGGER.info("Starting searchForms with criteria: {}", criteria);
            String validation = validationService.validateSearchFilters(criteria.getFilters());
            if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
                LOGGER.warn("Validation failed for search criteria: {}", validation);
                ProjectUtil.errorResponse(apiResponse, validation, HttpStatus.BAD_REQUEST);
                return apiResponse;
            }
            if (appConfig == null || appConfig.getFormIndexV2() == null) {
                LOGGER.error("Elasticsearch configuration is missing.");
                ProjectUtil.errorResponse(apiResponse, "Elasticsearch configuration is missing", HttpStatus.BAD_REQUEST);
                return apiResponse;
            }

            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery()
                    .should(QueryBuilders.termQuery(Constants.CONTEXT_TYPE, Constants.FORM))
                    .should(QueryBuilders.termQuery(Constants.CONTEXT_TYPE, Constants.ASSIGNMENT))
                    .minimumShouldMatch(1);

            if (criteria.getQuery() != null && !criteria.getQuery().trim().isEmpty()) {
                MultiMatchQueryBuilder multiMatchQuery = QueryBuilders.multiMatchQuery(criteria.getQuery())
                        .field("title.prefix", 2.0f)        // Autocomplete (edge_ngram)
                        .field("title", 1.5f)               // Fuzzy/substring (ngram or standard)
                        .field("title.keyword", 1.0f)       // Exact match
                        .type(MultiMatchQueryBuilder.Type.BEST_FIELDS)
                        .fuzziness(Fuzziness.AUTO);         // Typo tolerance

                queryBuilder.must(multiMatchQuery);
            }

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

            int page = (criteria.getPage() != null && criteria.getPage() >= 0) ? criteria.getPage() : 0;
            if (page > Integer.parseInt(appConfig.getMaxAllowedPage())) {
                LOGGER.warn("Page number {} exceeds max allowed {}", page, appConfig.getMaxAllowedPage());
                ProjectUtil.errorResponse(apiResponse, "Maximum allowed page number is " + appConfig.getMaxAllowedPage(), HttpStatus.BAD_REQUEST);
                return apiResponse;
            }
            int size = (criteria.getSize() != null && criteria.getSize() > 0) ? criteria.getSize() : 10;
            if (size > Integer.parseInt(appConfig.getMaxAllowedPageSize())) {
                LOGGER.warn("Page size {} exceeds max allowed {}", size, appConfig.getMaxAllowedPageSize());
                ProjectUtil.errorResponse(apiResponse, "Maximum allowed page size is " + appConfig.getMaxAllowedPageSize(), HttpStatus.BAD_REQUEST);
                return apiResponse;
            }
            int from = page * size;

            SortOrder sortOrder = Constants.DESC.equalsIgnoreCase(criteria.getSortOrder()) ? SortOrder.DESC : SortOrder.ASC;

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(queryBuilder)
                    .from(from)
                    .size(size)
                    .timeout(new TimeValue(Integer.parseInt(appConfig.getEsSearchTimeout()), TimeUnit.SECONDS));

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

            List<Map<String, Object>> forms = new ArrayList<>();
            Set<String> formIds = new HashSet<>();

            for (SearchHit hit : searchResponse.getHits().getHits()) {
                Map<String, Object> formMetadata = hit.getSourceAsMap();
                Map<String, Object> formResponse = new LinkedHashMap<>(formMetadata);
                formResponse.put(Constants.ID, hit.getId());
                formIds.add(formMetadata.get(Constants.FORM_ID).toString());
                forms.add(formResponse);
            }

            boolean includeFields = criteria.getFields() == null || criteria.getFields().contains(Constants.FIELDS);
            boolean includeMandatoryFields = criteria.getFields() == null || criteria.getFields().contains(Constants.MANDATORY_FIELDS);

            Map<String, List<Map<String, Object>>> formFieldsMap = Collections.emptyMap();
            if (includeFields && !CollectionUtils.isEmpty(formIds)) {
                int totalFieldsSize = size * Integer.parseInt(appConfig.getMaxAllowedFormFieldsSizeSearch());
                formFieldsMap = fetchAllFieldsForForms(client, formIds, totalFieldsSize);
            }

            Map<String, Long> submissionCounts = getSubmissionCountsForFormIds(formIds);
            List<Map<String, Object>> finalResults = new ArrayList<>();
            for (Map<String, Object> form : forms) {
                String formId = String.valueOf(form.get(Constants.FORM_ID));
                String contextType = String.valueOf(form.get(Constants.CONTEXT_TYPE));
                if (includeFields && !Constants.ASSIGNMENT.equalsIgnoreCase(contextType)) {
                    List<Map<String, Object>> fields = formFieldsMap.getOrDefault(formId, Collections.emptyList());
                    form.put(Constants.FIELDS, fields);
                }
                if (includeMandatoryFields) {
                    // Flatten mandatoryFields
                    List<Map<String, Object>> rawMandatoryFields =
                            (List<Map<String, Object>>) form.getOrDefault(Constants.MANDATORY_FIELDS, Collections.emptyList());
                    List<Map<String, Object>> flattenedMandatoryFields = new ArrayList<>();

                    if (!CollectionUtils.isEmpty(rawMandatoryFields)) {
                        for (Map<String, Object> field : rawMandatoryFields) {
                            if (MapUtils.isEmpty(field)) continue;
                            Map<String, Object> flatField = new HashMap<>(field);

                            Object additionalPropsObj = flatField.remove(Constants.ADDITIONAL_PROPERTIES);
                            if (additionalPropsObj instanceof Map) {
                                Map<String, Object> additionalProps = (Map<String, Object>) additionalPropsObj;
                                flatField.putAll(additionalProps);
                            }
                            flattenedMandatoryFields.add(flatField);
                        }
                        //Replace original with flattened version
                        form.put(Constants.MANDATORY_FIELDS, flattenedMandatoryFields);
                    }
                }
                Long count = submissionCounts.getOrDefault(formId, 0L);
                form.put(Constants.SUBMISSION_COUNT, count);
                finalResults.add(form);
            }
            Map<String, Object> content = new HashMap<>();
            content.put(Constants.COUNT, searchResponse.getHits().getTotalHits());
            content.put(Constants.CONTENT, finalResults);
            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put(Constants.RESPONSE, content);
            apiResponse.setResponse(responseMap);
            LOGGER.info("Returning {} forms in search response.", finalResults.size());
            return apiResponse;

        } catch (Exception e) {
            LOGGER.error("Error while fetching forms", e);
            ProjectUtil.errorResponse(apiResponse, "Error during Elasticsearch search: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return apiResponse;
        }
    }

    private Map<String, Long> getSubmissionCountsForFormIds(Set<String> formIds) {
        Map<String, Long> result = new HashMap<>();
        try {
            if (!CollectionUtils.isEmpty(formIds)) {
                SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                        .query(QueryBuilders.termsQuery(Constants.FORM_ID, formIds))
                        .size(0)
                        .aggregation(AggregationBuilders.terms("form_counts")
                                .field(Constants.FORM_ID)
                                .size(formIds.size()));

                SearchRequest request = new SearchRequest(appConfig.getFormDataIndexV2())
                        .source(sourceBuilder);

                SearchResponse response = client.search(request, RequestOptions.DEFAULT);
                Terms buckets = response.getAggregations() != null
                        ? response.getAggregations().get("form_counts")
                        : null;

                if (buckets != null) {
                    for (Terms.Bucket bucket : buckets.getBuckets()) {
                        result.put(bucket.getKeyAsString(), bucket.getDocCount());
                    }
                }
            }

        } catch (Exception e) {
            LOGGER.error("Failed to fetch submission counts", e);
        }

        return result;
    }

    /**
     * Fetch all fields for a set of formIds in a single query.
     */
    private Map<String, List<Map<String, Object>>> fetchAllFieldsForForms(RestHighLevelClient client, Set<String> formIds, int totalFieldsSize) throws IOException {
        BoolQueryBuilder query = QueryBuilders.boolQuery()
                .must(QueryBuilders.termsQuery(Constants.FORM_ID, formIds))
                .mustNot(QueryBuilders.termQuery(Constants.CONTEXT_TYPE, Constants.FORM));

        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                .query(query)
                .size(totalFieldsSize)
                .sort(Constants.ORDER, SortOrder.ASC);

        SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2())
                .source(sourceBuilder);

        SearchResponse response = client.search(searchRequest, RequestOptions.DEFAULT);

        Map<String, List<Map<String, Object>>> formFieldsMap = new HashMap<>();
        for (SearchHit hit : response.getHits()) {
            Map<String, Object> field = hit.getSourceAsMap();
            field.put(Constants.ID, hit.getId());
            String formId = field.get(Constants.FORM_ID).toString();
            // Flatten additionalProperties
            Object additionalPropsObj = field.remove(Constants.ADDITIONAL_PROPERTIES);
            if (additionalPropsObj instanceof Map) {
                Map<String, Object> additionalProps = (Map<String, Object>) additionalPropsObj;
                field.putAll(additionalProps);
            }

            formFieldsMap.computeIfAbsent(formId, k -> new ArrayList<>()).add(field);
        }
        return formFieldsMap;
    }

    public ApiResponse submitForm(FormSubmissionRequest request, String userId) {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.saveFormSubmit", "2.0");
        Map<String, Object> data = new HashMap<>();

        try {
            LOGGER.info("Starting form submission for formId={} by userId={}", request.getFormId(), userId);
            Map<String, Object> userInfo = new HashMap<>();
            String validation = validationService.validateSubmittedForm(request, userId, userInfo);
            if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
                LOGGER.warn("Validation failed for form submission. formId={}, userId={}, reason={}", request.getFormId(), userId, validation);
                ProjectUtil.errorResponse(response, validation, HttpStatus.INTERNAL_SERVER_ERROR);
                return response;
            }
            // 1️⃣ Determine status: use provided or default to SUBMITTED
            String status = StringUtils.isEmpty(request.getStatus())
                    ? Constants.SUBMITTED_CAPS : request.getStatus().toUpperCase();

            // Normalize each response
            List<QuestionResponse> normalizedResponses = new ArrayList<>();
            if (request.getResponses() != null) {
                for (QuestionResponse questionResponse : request.getResponses()) {
                    Object normalizedAnswer = getNormalizedAnswer(questionResponse.getAnswer());
                    normalizedResponses.add(QuestionResponse.builder()
                            .question(questionResponse.getQuestion())
                            .questionId(questionResponse.getQuestionId())
                            .answerType(questionResponse.getAnswerType())
                            .answer(normalizedAnswer)
                            .build());
                }
            }

            // 3️⃣ Build the form submission document
            FormSubmissionDocument submission = FormSubmissionDocument.builder()
                    .formId(request.getFormId())
                    .contextId(request.getContextId())
                    .contextName(request.getContextName())
                    .version(request.getVersion())
                    .status(status)
                    .submittedBy(userId)
                    .submittedDate(new Date())
                    .responses(normalizedResponses)
                    .submissionMeta(request.getSubmissionMeta())
                    .fullName((String) userInfo.get(Constants.FULL_NAME))
                    .build();

            // 5️⃣ Prepare and execute IndexRequest
            String docId = null;
            Map<String, Object> existingSubmission = isFormSubmissionExist(request.getFormId(), userId, request.getContextId());
            if (MapUtils.isNotEmpty(existingSubmission)) {
                docId = existingSubmission.get(Constants.DOC_ID).toString();
                submission.setUpdatedBy(userId);
                submission.setUpdatedDate(new Date());
                LOGGER.info("Existing submission found. Updating document with ID={}", docId);
            } else {
                docId = UUID.randomUUID().toString();
                LOGGER.info("No existing submission found. Creating new document with ID={}", docId);
            }
            String json = objectMapper.writeValueAsString(submission);
            IndexRequest indexRequest = new IndexRequest(appConfig.getFormDataIndexV2(), Constants.DOC_TYPE, docId)
                    .source(json, XContentType.JSON);

            IndexResponse esResponse = client.index(indexRequest, RequestOptions.DEFAULT);

            // 6️⃣ Return response
            data.put(Constants.DOCUMENT_ID, esResponse.getId());
            data.put(Constants.FORM_ID, request.getFormId());
            data.put(Constants.SAVED_STATUS, status);
            data.put(Constants.RESPONSES_COUNT, request.getResponses() != null ? request.getResponses().size() : 0);
            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put(Constants.RESPONSE, data);
            response.setResponse(responseMap);

            LOGGER.info("Form submission [{}] saved successfully. Doc ID: {}", request.getFormId(), esResponse.getId());
            return response;

        } catch (Exception e) {
            LOGGER.error("Error while submitting form: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Error while submitting form: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    private Object getNormalizedAnswer(Object answer) {
        if (answer == null) return ""; // return empty string if null
        // Convert primitive types to string
        if (answer instanceof String || answer instanceof Number || answer instanceof Boolean) {
            String str = String.valueOf(answer);
            return str.trim().isEmpty() ? "" : str;
        }
        // Handle list of primitive types
        if (answer instanceof List) {
            List<?> list = (List<?>) answer;

            boolean allPrimitive = true;
            for (Object item : list) {
                if (!(item instanceof String || item instanceof Number || item instanceof Boolean)) {
                    allPrimitive = false;
                    break;
                }
            }
            if (allPrimitive) {
                return list.stream()
                        .map(String::valueOf)
                        .map(String::trim)
                        .map(s -> s.isEmpty() ? "" : s)
                        .collect(Collectors.toList());
            } else {
                throw new IllegalArgumentException("Unsupported nested list type: Only lists of String, Number, or Boolean are allowed.");
            }
        }
        // Any other object type is unsupported
        throw new IllegalArgumentException("Unsupported answer type: " + answer.getClass().getName());
    }

    public ApiResponse getUserSavedForm(String formId, String status, String userId, String contextId) {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.getApplicationsById", "2.0");
        Map<String, Object> responseMap = new HashMap<>();
        try {
            LOGGER.info("Fetching saved form for formId={} status={} userId={}", formId, status, userId);
            if (isInvalid(formId)) {
                LOGGER.warn(Constants.ResponseMessages.FORM_ID_MISSING);
                ProjectUtil.errorResponse(response, Constants.ResponseMessages.FORM_ID_MISSING, HttpStatus.BAD_REQUEST);
                return response;
            }
            if (isInvalid(contextId)) {
                LOGGER.warn(Constants.ResponseMessages.CONTEXT_ID_MISSING);
                ProjectUtil.errorResponse(response, Constants.ResponseMessages.CONTEXT_ID_MISSING, HttpStatus.BAD_REQUEST);
                return response;
            }
            if (isInvalid(userId)) {
                LOGGER.warn(Constants.ResponseMessages.USER_ID_MISSING);
                ProjectUtil.errorResponse(response, Constants.ResponseMessages.USER_ID_MISSING, HttpStatus.BAD_REQUEST);
                return response;
            }
            Map<String, Object> userData = utilityService.getUsersReadData(userId);
            if (MapUtils.isEmpty(userData)) {
                LOGGER.warn("Invalid user ID: {}", userId);
                ProjectUtil.errorResponse(response, Constants.ResponseMessages.INVALID_USER_ID, HttpStatus.BAD_REQUEST);
                return response;
            }

            // Build query
            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                    .must(QueryBuilders.termQuery(Constants.SUBMITTED_BY, userId))
                    .must(QueryBuilders.termQuery(Constants.CONTEXT_ID, contextId));
            if (status != null && !status.isEmpty()) {
                query.must(QueryBuilders.termQuery(Constants.STATUS, status));
            }


            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(1)
                    .sort(Constants.SUBMITTED_DATE, SortOrder.DESC);

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                    .source(sourceBuilder);

            // Execute search
            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
            SearchHits hits = searchResponse.getHits();

            if (hits.getTotalHits() == 0) {
                LOGGER.info("No saved form found for formId={} userId={} status={}", formId, userId, status);
                responseMap.put(Constants.RESPONSE, new HashMap<>());
                response.setResponse(responseMap);
                return response;
            }

            SearchHit hit = hits.getAt(0);
            String json = hit.getSourceAsString();
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> data = mapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });

            responseMap.put(Constants.RESPONSE, data);
            response.setResponse(responseMap);
            LOGGER.info("Fetched saved form successfully for formId={} userId={}", formId, userId);
            return response;

        } catch (Exception e) {
            LOGGER.error("Error fetching saved form for formId [{}] and user [{}]: {}", formId, userId, e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Error fetching saved form: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    public ApiResponse getAllApplications(String formId) {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.getAllApplications", "2.0");
        Map<String, Object> responseMap = new HashMap<>();
        try {
            LOGGER.info("Fetching all submitted applications for formId={}", formId);
            if (isInvalid(formId)) {
                LOGGER.warn(Constants.ResponseMessages.FORM_ID_MISSING);
                ProjectUtil.errorResponse(response, Constants.ResponseMessages.FORM_ID_MISSING, HttpStatus.BAD_REQUEST);
                return response;
            }
            // Build query
            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                    .must(QueryBuilders.termQuery(Constants.STATUS, Constants.SUBMITTED_CAPS));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(Integer.parseInt(appConfig.getGetAllApplicationsResponseSize()))
                    .sort(Constants.CREATED_DATE, SortOrder.DESC);

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                    .source(sourceBuilder);

            // Execute search
            SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
            SearchHits hits = searchResponse.getHits();

            if (hits.getTotalHits() == 0) {
                LOGGER.info("No submitted applications found for formId={}", formId);
                responseMap.put(Constants.RESPONSE, new HashMap<>());
                response.setResponse(responseMap);
                return response;
            }

            List<Map<String, Object>> resultListMap = new ArrayList<>();
            for (SearchHit hit : hits.getHits()) {
                Map<String, Object> source = hit.getSourceAsMap();
                resultListMap.add(source);

            }
            LOGGER.info("Fetched {} submitted applications for formId={}", resultListMap.size(), formId);
            responseMap.put(Constants.COUNT, hits.getTotalHits());
            responseMap.put(Constants.RESPONSE, resultListMap);
            response.setResponse(responseMap);
            return response;

        } catch (Exception e) {
            LOGGER.error("Error fetching saved form for formId {}:", formId, e);
            ProjectUtil.errorResponse(response, "Error fetching saved form: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    public ApiResponse searchUserFeedbackForms(SearchCriteria criteria) {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.submission.search", "2.0");
        try {

            LOGGER.info("Starting user submitted form search with criteria: {}", criteria);
            String validation = validationService.validateSearchFilters(criteria.getFilters());
            if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
                LOGGER.warn("Search validation failed: {}", validation);
                ProjectUtil.errorResponse(response, validation, HttpStatus.INTERNAL_SERVER_ERROR);
                return response;
            }
            if (appConfig == null || appConfig.getFormDataIndexV2() == null) {
                LOGGER.error("Elasticsearch configuration is missing");
                ProjectUtil.errorResponse(response, "Elasticsearch configuration is missing", HttpStatus.BAD_REQUEST);
                return response;
            }

            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();

            if (criteria.getQuery() != null && !criteria.getQuery().trim().isEmpty()) {
                MultiMatchQueryBuilder multiMatchQuery = QueryBuilders.multiMatchQuery(criteria.getQuery())
                        .field("fullName.prefix", 2.0f)        // Autocomplete (edge_ngram)
                        .field("fullName", 1.5f)               // Fuzzy/substring (ngram or standard)
                        .field("fullName.keyword", 1.0f)       // Exact match
                        .type(MultiMatchQueryBuilder.Type.BEST_FIELDS)
                        .fuzziness(Fuzziness.AUTO);         // Typo tolerance
                queryBuilder.must(multiMatchQuery);
            }

            if (criteria.getFilters() != null && !criteria.getFilters().isEmpty()) {
                for (Map.Entry<String, Object> entry : criteria.getFilters().entrySet()) {
                    Object valueForList = entry.getValue();
                    if (entry.getValue() instanceof String) {
                        String value = (String) entry.getValue();
                        if (value.contains("*")) {
                            queryBuilder.must(QueryBuilders.wildcardQuery(entry.getKey(), value));
                        } else {
                            queryBuilder.must(QueryBuilders.termQuery(entry.getKey(), value));
                        }
                    } else if (valueForList instanceof List) {
                        List<?> listValues = (List<?>) valueForList;
                        if (CollectionUtils.isEmpty(listValues)) {
                            LOGGER.warn("Filter '{}' has null list value", entry.getKey());
                            ProjectUtil.errorResponse(response,
                                    "Filter '" + entry.getKey() + "' contains a null list value.",
                                    HttpStatus.BAD_REQUEST);
                            return response;
                        }
                        int maxListSize = appConfig.getMaxAllowedFilterListSize();
                        if (listValues.size() > maxListSize) {
                            LOGGER.warn("Filter '{}' list size {} exceeds allowed limit {}", entry.getKey(), listValues.size(), maxListSize);
                            ProjectUtil.errorResponse(response,
                                    "Too many values provided for filter '" + entry.getKey() + "' (max allowed = " + maxListSize + ").",
                                    HttpStatus.BAD_REQUEST);
                            return response;
                        }
                        queryBuilder.must(QueryBuilders.termsQuery(entry.getKey(), listValues));
                    } else {
                        queryBuilder.must(QueryBuilders.termQuery(entry.getKey(), entry.getValue()));
                    }
                }
            }

            int page = (criteria.getPage() != null && criteria.getPage() >= 0) ? criteria.getPage() : 0;
            if (page > Integer.parseInt(appConfig.getMaxAllowedPage())) {
                LOGGER.warn("Page number {} exceeds max allowed {}", page, appConfig.getMaxAllowedPage());
                ProjectUtil.errorResponse(response, "Maximum page number exceeded (max = " + appConfig.getMaxAllowedPage() + ").", HttpStatus.BAD_REQUEST);
                return response;
            }

            int size = (criteria.getSize() != null && criteria.getSize() >= 0) ? criteria.getSize() : 20;
            if (size > Integer.parseInt(appConfig.getMaxAllowedPageSize())) {
                LOGGER.warn("Page size {} exceeds max allowed {}", size, appConfig.getMaxAllowedPageSize());
                ProjectUtil.errorResponse(response, "Maximum page size exceeded (max = " + appConfig.getMaxAllowedPageSize() + ").", HttpStatus.BAD_REQUEST);
                return response;
            }

            int from = page * size;

            SortOrder sortOrder = Constants.DESC_CAPS.equalsIgnoreCase(criteria.getSortOrder()) ? SortOrder.DESC : SortOrder.ASC;

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(queryBuilder)
                    .from(from)
                    .size(size)
                    .timeout(new TimeValue(Integer.parseInt(appConfig.getEsSearchTimeout()), TimeUnit.SECONDS));

            if (criteria.getSortBy() != null && !criteria.getSortBy().isEmpty()) {
                sourceBuilder.sort(criteria.getSortBy(), sortOrder);
            }

            if (criteria.getFields() != null && !criteria.getFields().isEmpty()) {
                sourceBuilder.fetchSource(criteria.getFields().toArray(new String[0]), null);
            }

            // ---------------- Aggregations ----------------
            if (StringUtils.isNotEmpty(criteria.getGroupBy())) {
                TermsAggregationBuilder aggregation = AggregationBuilders
                        .terms("groupedCounts")
                        .field(criteria.getGroupBy());

                if (Constants.CONTEXT_ID.equalsIgnoreCase(criteria.getGroupBy())) {
                    TopHitsAggregationBuilder contextNameAgg = AggregationBuilders
                            .topHits(Constants.CONTEXT_NAME)
                            .size(1)
                            .fetchSource(new String[]{Constants.CONTEXT_NAME}, null);
                    aggregation.subAggregation(contextNameAgg);
                }

                sourceBuilder.aggregation(aggregation);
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
            Map<String, Object> content = new HashMap<>();
            content.put(Constants.COUNT, totalHits);
            content.put(Constants.CONTENT, records);
            // ---------------- Parse Aggregations ----------------
            if (!StringUtils.isEmpty(criteria.getGroupBy()) && searchResponse.getAggregations() != null) {
                Terms termsAgg = searchResponse.getAggregations().get("groupedCounts");
                if (termsAgg != null) {
                    List<Map<String, Object>> buckets = new ArrayList<>();
                    for (Terms.Bucket bucket : termsAgg.getBuckets()) {
                        Map<String, Object> bucketMap = new HashMap<>();
                        bucketMap.put(criteria.getGroupBy(), bucket.getKeyAsString());
                        bucketMap.put(Constants.COUNT, bucket.getDocCount());

                        if (Constants.CONTEXT_ID.equalsIgnoreCase(criteria.getGroupBy())) {
                            ParsedTopHits topHits = bucket.getAggregations().get(Constants.CONTEXT_NAME);
                            if (topHits != null && topHits.getHits().getHits().length > 0) {
                                Object contextName = topHits.getHits().getAt(0).getSourceAsMap().get(Constants.CONTEXT_NAME);
                                if (contextName != null) {
                                    bucketMap.put(Constants.CONTEXT_NAME, contextName);
                                }
                            }
                        }
                        buckets.add(bucketMap);
                    }
                    content.put("groupedData", buckets);
                }
            }

            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put(Constants.RESPONSE, content);
            response.setResponse(responseMap);
            LOGGER.info("Returning {} submitted form(s)", records.size());
            return response;
        } catch (Exception e) {
            LOGGER.error("Error while fetching the records", e);
            ProjectUtil.errorResponse(response, "Error during Elasticsearch search: " + e.getMessage(), HttpStatus.BAD_REQUEST);
            return response;
        }
    }

    private Map<String, Object> isFormSubmissionExist(String formId, String userId, String contextId) {
        try {
            // Build query
            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                    .must(QueryBuilders.termQuery(Constants.SUBMITTED_BY, userId))
                    .must(QueryBuilders.termQuery(Constants.CONTEXT_ID, contextId));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(1)
                    .sort(Constants.SUBMITTED_DATE, SortOrder.DESC)
                    .fetchSource(true); // get the full _source (more useful)

            SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                    .source(sourceBuilder);

            // Execute search
            SearchHits hits = client.search(searchRequest, RequestOptions.DEFAULT).getHits();

            if (hits.getTotalHits() == 0) {
                return null;
            }
            SearchHit hit = hits.getAt(0);
            Map<String, Object> response = hit.getSourceAsMap();
            response.put(Constants.DOC_ID, hit.getId());
            return response;

        } catch (Exception e) {
            LOGGER.error("Error fetching saved form for formId [{}] and user [{}]: {}", formId, userId, e.getMessage(), e);
            throw new RuntimeException("Error fetching user form submission record", e);
        }
    }

    private boolean isInvalid(String value) {
        return org.apache.commons.lang3.StringUtils.isBlank(value);
    }

    private Map<String, Object> getFormInfoByFormId(String formId) {
        try {
            SearchRequest searchRequest = new SearchRequest(appConfig.getFormIndexV2());

            BoolQueryBuilder query = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.termQuery(Constants.FORM_ID, formId));

            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                    .query(query)
                    .size(1);

            searchRequest.source(sourceBuilder);

            SearchResponse response = elasticsearchRepo.executeSearchRequest(searchRequest);

            if (response.getHits().getTotalHits() > 0) {
                SearchHit hit = response.getHits().getAt(0);
                Map<String, Object> source = hit.getSourceAsMap();

                Map<String, Object> result = new HashMap<>();
                result.put(Constants.CONTEXT_TYPE, source.get(Constants.CONTEXT_TYPE));

                // nested additionalProperties
                Object additionalPropsObj = source.get(Constants.ADDITIONAL_PROPERTIES);
                if (additionalPropsObj instanceof Map) {
                    Map<String, Object> additionalProps = (Map<String, Object>) additionalPropsObj;
                    result.put(Constants.COURSE_ID, additionalProps.get(Constants.COURSE_ID));
                } else {
                    result.put(Constants.COURSE_ID, null);
                }

                return result;
            }
        } catch (Exception e) {
            LOGGER.error("Error while fetching form by formId={}", formId, e);
        }
        return null;
    }

    @Override
    public ApiResponse saveFeedback(FeedbackRequest request, String userId) throws IOException {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.feedback", "1.0");
        Map<String, Object> data = new HashMap<>();
        try {
            LOGGER.info("Starting feedback submission by userId={}", userId);
            String validation = validationService.validateFeedback(request, userId);
            if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
                LOGGER.warn("Validation failed for feedback submission. userId={}, reason={}", userId, validation);
                ProjectUtil.errorResponse(response, validation, HttpStatus.INTERNAL_SERVER_ERROR);
                return response;
            }
            Map<String, Object> existingSubmission = isFormSubmissionExist(request.getFormId(), request.getSubmittedBy(), request.getContextId());
            if (MapUtils.isEmpty(existingSubmission)) {
                ProjectUtil.errorResponse(response, "No submission found for formId=" + request.getFormId(),
                        HttpStatus.NOT_FOUND);
                return response;
            }
            if (!Constants.SUBMITTED_CAPS.equalsIgnoreCase(existingSubmission.get(Constants.STATUS).toString())) {
                ProjectUtil.errorResponse(response, "Invalid status. Only SUBMITTED assignment is allowed to give feedback" + request.getFormId(),
                        HttpStatus.BAD_REQUEST);
                return response;
            }
            String docId = existingSubmission.get(Constants.DOC_ID).toString();
            existingSubmission.remove(Constants.DOC_ID);
            FormSubmissionDocument submission = objectMapper.convertValue(existingSubmission, FormSubmissionDocument.class);

            String status = Constants.EVALUATED;
            if (StringUtils.isNotEmpty(request.getStatus())
                    && "Evaluated".equalsIgnoreCase(request.getStatus())) {
                status = request.getStatus().toUpperCase();
            }
            submission.setStatus(status);
            submission.setUpdatedBy(userId);
            submission.setUpdatedDate(new Date());

            Map<String, Object> submissionMeta = new HashMap<>();
            submissionMeta.put(Constants.TOTAL_MARKS_GIVEN, request.getMarksGiven());
            submissionMeta.put(Constants.MAXIMUM_MARKS, request.getMaximumMarks());
            submissionMeta.put(Constants.INSTRUCTOR_FEEDBACK, request.getInstructorFeedback());
            submissionMeta.put(Constants.INSTRUCTOR_ID, userId);
            submission.setSubmissionMeta(submissionMeta);
            String json = objectMapper.writeValueAsString(submission);
            IndexRequest indexRequest = new IndexRequest(appConfig.getFormDataIndexV2(), Constants.DOC_TYPE, docId)
                    .source(json, XContentType.JSON);

            IndexResponse esResponse = client.index(indexRequest, RequestOptions.DEFAULT);

            data.put(Constants.DOCUMENT_ID, esResponse.getId());
            data.put(Constants.FORM_ID, request.getFormId());
            data.put(Constants.SAVED_STATUS, submission.getStatus());
            Map<String, Object> responseMap = new HashMap<>();
            responseMap.put(Constants.RESPONSE, data);
            response.setResponse(responseMap);

            LOGGER.info("Feedback submission [{}] saved successfully. Doc ID: {}", request.getFormId(), esResponse.getId());
            return response;
        } catch (Exception e) {
            LOGGER.error("Error while submitting feedback: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Error while submitting feedback: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    @Override
    public ApiResponse processAssignmentAnswer(FormSubmissionRequest request, String userId, boolean isDraft) throws IOException {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.processAssignmentAnswer", "1.0");
        try {
            LOGGER.info("Starting process to {} assignment answer for formId={} by userId={}",
                    (isDraft ? "preview" : "submit"), request.getFormId(), userId);

            String validation = validationService.validateAnswerForAssignment(request, userId);
            if (!Constants.ResponseCodes.SUCCESS.equals(validation)) {
                LOGGER.warn("Validation failed. formId={}, userId={}, reason={}", request.getFormId(), userId, validation);
                ProjectUtil.errorResponse(response, validation, HttpStatus.BAD_REQUEST);
                return response;
            }

            Map<String, Object> formInfo = getFormInfoByFormId(request.getFormId());
            if (MapUtils.isEmpty(formInfo)) {
                LOGGER.warn("Assignment not found for formId={}", request.getFormId());
                ProjectUtil.errorResponse(response,
                        "Assignment not found for formId=" + request.getFormId(),
                        HttpStatus.BAD_REQUEST);
                return response;
            }
            if (!Constants.ASSIGNMENT.equalsIgnoreCase((String) formInfo.get(Constants.CONTEXT_TYPE))) {
                LOGGER.warn("Form is not of type assignment. formId={}", request.getFormId());
                ProjectUtil.errorResponse(response,
                        "Form is not of type assignment. formId=" + request.getFormId(),
                        HttpStatus.BAD_REQUEST);
                return response;
            }
            String courseId = (String) formInfo.get(Constants.COURSE_ID);

            if (isDraft) {
                return handlePreviewSubmission(request, userId, courseId, Constants.DRAFT);
            } else {
                return handleFinalSubmission(request, userId, courseId, Constants.SUBMITTED_CAPS);
            }

        } catch (Exception e) {
            LOGGER.error("Error while processing assignment answer: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Error while processing assignment answer: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    public ApiResponse submitFormV1ToV2(IncomingData incomingData, String submittedBy) throws IOException {
        ApiResponse apiResponse = ProjectUtil.createDefaultResponse("api.saveFormSubmit", "2.0");
        String formId = String.valueOf(incomingData.getFormId());

        //Validate data object
        Map<String, Object> dataObject = (Map<String, Object>) incomingData.getDataObject();
        if (MapUtils.isEmpty(dataObject)) {
            ProjectUtil.errorResponse(apiResponse, "Form data object is empty", HttpStatus.BAD_REQUEST);
            return apiResponse;
        }

        //Fetch form structure
        ApiResponse formReadResponse = getFormById(formId);
        Map<String, Object> formReadResponseData = (Map<String, Object>) formReadResponse.get(Constants.RESPONSE);
        if (!MapUtils.isEmpty(formReadResponseData)) {
            List<Map<String, Object>> fields = (List<Map<String, Object>>) formReadResponseData.get(Constants.FIELDS);
            //Build question-response list
            List<QuestionResponse> questionAnswerObject = new ArrayList<>();
            for (Map<String, Object> field : fields) {
                String question = String.valueOf(field.get(Constants.NAME));
                String contextType = (String) field.get(Constants.CONTEXT_TYPE);
                if (Constants.QUESTION.equalsIgnoreCase(contextType)) {
                    Object answerValue = dataObject.get(question)!=null? dataObject.get(question) : "";
                    QuestionResponse questionResponse = new QuestionResponse();
                    questionResponse.setQuestion(question);
                    questionResponse.setAnswer(answerValue);
                    questionResponse.setAnswerType(String.valueOf(field.get(Constants.FIELD_TYPE)));
                    questionResponse.setQuestionId(String.valueOf(field.get(Constants.ID)));
                    questionAnswerObject.add(questionResponse);
                }
            }

            // Extract contextId and contextName from data
            String courseIdAndName = (String) dataObject.get("Course ID and Name");
            if (StringUtils.isEmpty(courseIdAndName)) {
                LOGGER.error("Course ID and Name is null for formId: {}", formId);
                ProjectUtil.errorResponse(apiResponse, "Course ID and Name is missing", HttpStatus.BAD_REQUEST);
                return apiResponse;
            }

            String[] parts = courseIdAndName.split(",", 2);
            String contextId = parts.length > 0 ? parts[0].trim() : "";
            String contextName = parts.length > 1 ? parts[1].trim() : "";

            if (contextId.isEmpty() || contextName.isEmpty()) {
                ProjectUtil.errorResponse(apiResponse, "Invalid Course ID and Name format", HttpStatus.BAD_REQUEST);
                return apiResponse;
            }

            FormSubmissionRequest formSubmissionRequest = new FormSubmissionRequest();
            formSubmissionRequest.setFormId(formId);
            formSubmissionRequest.setContextId(contextId);
            formSubmissionRequest.setContextName(contextName);
            formSubmissionRequest.setResponses(questionAnswerObject);
            formSubmissionRequest.setStatus(Constants.SUBMITTED_CAPS);
            formSubmissionRequest.setVersion(incomingData.getVersion());

            apiResponse = submitForm(formSubmissionRequest, submittedBy);
        } else {
            LOGGER.error("Form is not available");
            ProjectUtil.errorResponse(apiResponse, "Form is not available", HttpStatus.BAD_REQUEST);
        }
        return apiResponse;
    }

    public ApiResponse handlePreviewSubmission(FormSubmissionRequest request, String userId, String courseId, String status) throws IOException {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.handlePreviewSubmission", "1.0");
        try {
            LOGGER.info("Handling PREVIEW for formId={} userId={}", request.getFormId(), userId);

            FormSubmissionDocument submission = FormSubmissionDocument.builder()
                    .formId(request.getFormId())
                    .contextId(courseId)
                    .status(status)
                    .submittedBy(userId)
                    .submittedDate(new Date())
                    .submitUrl(request.getSubmitUrl())
                    .submissionMeta(request.getSubmissionMeta())
                    .build();

            String docId;
            Map<String, Object> existingSubmission = isFormSubmissionExist(request.getFormId(), userId, courseId);
            if (MapUtils.isNotEmpty(existingSubmission)) {
                String existingStatus = (String) existingSubmission.get(Constants.STATUS);

                if (Constants.SUBMITTED_CAPS.equalsIgnoreCase(existingStatus)) {
                    LOGGER.warn("User {} tried PREVIEW but already SUBMITTED", userId);
                    ProjectUtil.errorResponse(response, "Assignment already submitted. Preview not allowed.",
                            HttpStatus.BAD_REQUEST);
                    return response;
                }

                docId = existingSubmission.get(Constants.DOC_ID).toString();
                submission.setUpdatedBy(userId);
                submission.setUpdatedDate(new Date());
            } else {
                docId = UUID.randomUUID().toString();
                LOGGER.info("Creating new PREVIEW docId={}", docId);
            }

            return saveSubmissionToEs(submission, docId, request.getFormId(), status, response);

        } catch (Exception e) {
            LOGGER.error("Error in preview submission: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Error in preview submission: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    public ApiResponse handleFinalSubmission(FormSubmissionRequest request, String userId, String courseId, String status) throws IOException {
        ApiResponse response = ProjectUtil.createDefaultResponse("api.handleFinalSubmission", "1.0");
        try {
            LOGGER.info("Handling FINAL SUBMIT for formId={} userId={}", request.getFormId(), userId);

            FormSubmissionDocument submission = FormSubmissionDocument.builder()
                    .formId(request.getFormId())
                    .contextId(courseId)
                    .status(status)
                    .submittedBy(userId)
                    .submitUrl(request.getSubmitUrl())
                    .submissionMeta(request.getSubmissionMeta())
                    .build();

            String docId;
            Map<String, Object> existingSubmission = isFormSubmissionExist(request.getFormId(), userId, courseId);
            if (MapUtils.isNotEmpty(existingSubmission)) {
                String existingStatus = (String) existingSubmission.get(Constants.STATUS);

                if (Constants.SUBMITTED_CAPS.equalsIgnoreCase(existingStatus)) {
                    LOGGER.warn("User {} tried RESUBMIT but already SUBMITTED", userId);
                    ProjectUtil.errorResponse(response, "Assignment already submitted. Resubmission not allowed.",
                            HttpStatus.BAD_REQUEST);
                    return response;
                }

                Object docIdObj = existingSubmission.get(Constants.DOC_ID);
                docId = (docIdObj != null) ? docIdObj.toString() : UUID.randomUUID().toString();

                Object createdDateObj = existingSubmission.get(Constants.SUBMITTED_DATE);
                if (createdDateObj instanceof Date) {
                    submission.setSubmittedDate((Date) createdDateObj);
                } else {
                    submission.setSubmittedDate(new Date());
                }
                submission.setUpdatedBy(userId);
                submission.setUpdatedDate(new Date());
            } else {
                docId = UUID.randomUUID().toString();
                submission.setSubmittedDate(new Date());
                LOGGER.info("Creating fresh SUBMITTED docId={}", docId);
            }

            return saveSubmissionToEs(submission, docId, request.getFormId(), status, response);

        } catch (Exception e) {
            LOGGER.error("Error in final submission: {}", e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Error in final submission: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }

    private ApiResponse saveSubmissionToEs(FormSubmissionDocument submission, String docId,
                                           String formId, String status, ApiResponse response) throws IOException {
        String json = objectMapper.writeValueAsString(submission);
        IndexRequest indexRequest = new IndexRequest(appConfig.getFormDataIndexV2(), Constants.DOC_TYPE, docId)
                .source(json, XContentType.JSON);

        IndexResponse esResponse = client.index(indexRequest, RequestOptions.DEFAULT);

        Map<String, Object> data = new HashMap<>();
        data.put(Constants.DOCUMENT_ID, esResponse.getId());
        data.put(Constants.FORM_ID, formId);
        data.put(Constants.SAVED_STATUS, status);

        Map<String, Object> responseMap = new HashMap<>();
        responseMap.put(Constants.RESPONSE, data);
        response.setResponse(responseMap);

        LOGGER.info("Saved assignment [{}] with status={} docId={}", formId, status, esResponse.getId());
        return response;
    }

    public ApiResponse getUserSavedFormsBulk(Map<String, Object> requestBody) {
        ApiResponse response = ProjectUtil.createDefaultResponse(Constants.BULK_GET_APPLICATIONS_BY_ID, Constants.API_VERSION_V2);
        Map<String, Object> responseMap = new HashMap<>();
        String userId = (String) requestBody.get(Constants.Parameters.USER_ID);
        List<Map<String, String>> formContextList =
                (List<Map<String, String>>) requestBody.get(Constants.Parameters.FORM_CONTEXT_LIST);

        try {
            LOGGER.info("Fetching bulk saved forms for userId={} totalFormCount={}", userId,
                    formContextList != null ? formContextList.size() : 0);

            if (isInvalid(userId)) {
                LOGGER.warn(Constants.ResponseMessages.USER_ID_MISSING);
                ProjectUtil.errorResponse(response, Constants.ResponseMessages.USER_ID_MISSING, HttpStatus.BAD_REQUEST);
                return response;
            }

            if (CollectionUtils.isEmpty(formContextList)) {
                LOGGER.warn("Form context list is empty");
                ProjectUtil.errorResponse(response, "Form context list cannot be empty", HttpStatus.BAD_REQUEST);
                return response;
            }

            int batchSize = appConfig.getMaxBulkFetchLimit();
            LOGGER.info("Using batch size: {}", batchSize);

            Set<String> submittedKeys = new HashSet<>();

            for (int i = 0; i < formContextList.size(); i += batchSize) {
                int end = Math.min(i + batchSize, formContextList.size());
                List<Map<String, String>> batchList = formContextList.subList(i, end);

                BoolQueryBuilder query = QueryBuilders.boolQuery()
                        .must(QueryBuilders.termQuery(Constants.SUBMITTED_BY, userId))
                        .must(QueryBuilders.termQuery(Constants.STATUS, Constants.SUBMITTED_CAPS));

                BoolQueryBuilder shouldQueries = QueryBuilders.boolQuery();
                int validPairs = 0;

                for (Map<String, String> item : batchList) {
                    String formId = item.get(Constants.FORM_ID);
                    String contextId = item.get(Constants.CONTEXT_ID);
                    if (StringUtils.isNotBlank(formId) && StringUtils.isNotBlank(contextId)) {
                        BoolQueryBuilder pairQuery = QueryBuilders.boolQuery()
                                .must(QueryBuilders.termQuery(Constants.FORM_ID, formId))
                                .must(QueryBuilders.termQuery(Constants.CONTEXT_ID, contextId));
                        shouldQueries.should(pairQuery);
                        validPairs++;
                    }
                }

                if (validPairs == 0) {
                    LOGGER.warn("No valid formId-contextId pairs found in this batch, skipping...");
                    continue;
                }

                shouldQueries.minimumShouldMatch(1);
                query.must(shouldQueries);

                SearchSourceBuilder sourceBuilder = new SearchSourceBuilder()
                        .query(query)
                        .fetchSource(new String[]{Constants.FORM_ID, Constants.CONTEXT_ID, Constants.STATUS}, null)
                        .size(validPairs);

                SearchRequest searchRequest = new SearchRequest(appConfig.getFormDataIndexV2())
                        .source(sourceBuilder);

                SearchResponse searchResponse = client.search(searchRequest, RequestOptions.DEFAULT);
                SearchHits hits = searchResponse.getHits();

                for (SearchHit hit : hits.getHits()) {
                    Map<String, Object> data = hit.getSourceAsMap();
                    String formId = (String) data.get(Constants.FORM_ID);
                    String contextId = (String) data.get(Constants.CONTEXT_ID);
                    if (StringUtils.isNotBlank(formId) && StringUtils.isNotBlank(contextId)) {
                        submittedKeys.add(formId + "_" + contextId);
                    }
                }

                LOGGER.info("Batch [{}-{}] fetched {} hits from ES", i, end, hits.getHits().length);
            }

            List<Map<String, Object>> submissionStatusList = new ArrayList<>();
            for (Map<String, String> item : formContextList) {
                String formId = item.get(Constants.FORM_ID);
                String contextId = item.get(Constants.CONTEXT_ID);
                boolean submitted = submittedKeys.contains(formId + "_" + contextId);

                Map<String, Object> entry = new HashMap<>();
                entry.put(Constants.FORM_ID, formId);
                entry.put(Constants.CONTEXT_ID, contextId);
                entry.put(Constants.SUBMITTED, submitted);
                submissionStatusList.add(entry);
            }

            responseMap.put(Constants.RESPONSE, submissionStatusList);
            response.setResponse(responseMap);

            LOGGER.info("Fetched saved form statuses successfully for userId={} totalIdentifiers={} totalFound={}",
                    userId, formContextList.size(), submittedKeys.size());
            return response;

        } catch (Exception e) {
            LOGGER.error("Error fetching bulk saved forms for user [{}]: {}", userId, e.getMessage(), e);
            ProjectUtil.errorResponse(response, "Error fetching bulk saved forms: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            return response;
        }
    }
}
