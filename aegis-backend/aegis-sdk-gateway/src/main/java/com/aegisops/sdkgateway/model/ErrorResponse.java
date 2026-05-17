package com.aegisops.sdkgateway.model;

public record ErrorResponse(
    String errorCode,
    String errorMessage,
    boolean retryable,
    String traceId
) {
}