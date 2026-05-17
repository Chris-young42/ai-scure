package com.aegisops.hookservice.model;

public record ErrorResponse(
    String errorCode,
    String errorMessage,
    boolean retryable,
    String traceId
) {
}