package com.tarento.formservice.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public class ResponseGenerator {

	private static final ObjectMapper objectMapper = new ObjectMapper();

	public static String failureResponse() throws JsonProcessingException {
		ObjectNode response = objectMapper.createObjectNode();
		response.put(JsonKey.STATUS_CODE, ResponseCode.FAILURE.getErrorCode());
		response.put(JsonKey.STATUS_MESSAGE, ResponseCode.FAILURE.getErrorMessage());
		response.put(JsonKey.ERROR_MESSAGE, ResponseCode.FAILURE.getErrorMessage());
		return JSONObjectUtil.getJsonString(objectMapper, response);
	}

	public static String failureResponse(String message) throws JsonProcessingException {
		ObjectNode actualResponse = objectMapper.createObjectNode();

		ObjectNode response = objectMapper.createObjectNode();
		response.put(JsonKey.STATUS_CODE, ResponseCode.FAILURE.getErrorCode());
		response.put(JsonKey.STATUS_MESSAGE, ResponseCode.FAILURE.getErrorMessage());
		response.put(JsonKey.ERROR_MESSAGE, message);
		actualResponse.putPOJO(JsonKey.STATUS, response);

		return JSONObjectUtil.getJsonString(objectMapper, actualResponse);
	}

	public static String failureResponse(String errorCode, String message) throws JsonProcessingException {
		ObjectNode actualResponse = objectMapper.createObjectNode();

		ObjectNode response = objectMapper.createObjectNode();
		response.put(errorCode, message);
		response.put(JsonKey.STATUS_MESSAGE, message);
		response.put(JsonKey.ERROR_MESSAGE, message);
		actualResponse.putPOJO(JsonKey.STATUS, response);

		return JSONObjectUtil.getJsonString(objectMapper, actualResponse);
	}

	public static String successResponse(Object obj) throws JsonProcessingException {
		ObjectNode actualResponse = objectMapper.createObjectNode();

		ObjectNode response = objectMapper.createObjectNode();
		response.put(JsonKey.STATUS_CODE, ResponseCode.Success.getErrorCode());
		response.put(JsonKey.STATUS_MESSAGE, ResponseCode.Success.getErrorMessage());
		response.put(JsonKey.ERROR_MESSAGE, "");
		actualResponse.putPOJO(JsonKey.STATUS, response);
		if (obj != null) {
			actualResponse.putPOJO(JsonKey.RESPONSE_DATA, obj);
		}

		return JSONObjectUtil.getJsonString(objectMapper, actualResponse);
	}
	
	/**
	 * this method will crate success response and send to controller.
	 *
	 * @return ObjectNode object.
	 */
	public static String successResponse(String message) throws JsonProcessingException {
		ObjectNode actualResponse = objectMapper.createObjectNode();
		ObjectNode response = objectMapper.createObjectNode();
		response.put(JsonKey.STATUS_CODE, ResponseCode.Success.getErrorCode());
		response.put(JsonKey.STATUS_MESSAGE, ResponseCode.Success.getErrorMessage());
		// response.put(JsonKey.SUCCESS_MESSAGE, message);
		actualResponse.putPOJO(JsonKey.STATUS, response);
		response.put(JsonKey.ERROR_MESSAGE, "");
		actualResponse.putPOJO(JsonKey.STATUS, response);
		if (message != null) {
			actualResponse.putPOJO(JsonKey.RESPONSE_DATA, message);
		}

		return JSONObjectUtil.getJsonString(objectMapper, actualResponse);
	}

	public static ObjectNode successResponseV2(Object data) {
		ObjectNode response = objectMapper.createObjectNode();
		ObjectNode status = objectMapper.createObjectNode();

		status.put(JsonKey.STATUS_CODE, ResponseCodeV2.SUCCESS.getErrorCode());
		status.put(JsonKey.STATUS_MESSAGE, ResponseCodeV2.SUCCESS.getErrorMessage());
		status.put(JsonKey.ERROR_MESSAGE, "");

		response.set(JsonKey.STATUS, status);
		response.set(JsonKey.RESPONSE_DATA, objectMapper.valueToTree(data));

		return response;
	}

	public static ObjectNode failureResponseV2(ResponseCodeV2 code, String message) {
		ObjectNode response = objectMapper.createObjectNode();
		ObjectNode status = objectMapper.createObjectNode();

		status.put(JsonKey.STATUS_CODE, code.getErrorCode());
		status.put(JsonKey.STATUS_MESSAGE, code.getErrorMessage());
		status.put(JsonKey.ERROR_MESSAGE, message);

		response.set(JsonKey.STATUS, status);

		return response;
	}

	public static ResponseEntity<ObjectNode> buildResponse(Map<String, Object> response) {
		if (response != null && Constants.ResponseCodes.SUCCESS.equals(response.get(Constants.STATUS))) {
			return ResponseEntity.ok(successResponseV2(response.get(Constants.DATA)));
		} else {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(failureResponseV2(
							ResponseCodeV2.INTERNAL_SERVER_ERROR,
							response != null ? (String) response.get(Constants.MESSAGE) : Constants.ResponseMessages.ERROR_MESSAGE));
		}
	}

	public static ResponseEntity<ObjectNode> badRequest(String message) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(failureResponseV2(ResponseCodeV2.VALIDATION_ERROR, message));
	}

}
