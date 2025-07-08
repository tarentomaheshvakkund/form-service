package com.tarento.formservice.utils;

import lombok.Getter;

@Getter
public enum ResponseCodeV2 {
    SUCCESS("200", "SUCCESS"),
    FAILURE("400", "FAILURE"),
    VALIDATION_ERROR("422", "Validation failed"),
    NOT_FOUND("404", "Resource not found"),
    INTERNAL_SERVER_ERROR("500", "Internal server error"),
    UNAUTHORIZED("401", "Unauthorized access"),
    FORBIDDEN("403", "Forbidden"),
    CONFLICT("409", "Conflict"),
    BAD_REQUEST("400", "Bad request"),
    CREATED("201", "Created"),
    ACCEPTED("202", "Accepted");

    private final String errorCode;
    private final String errorMessage;

    ResponseCodeV2(String errorCode, String errorMessage) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}


