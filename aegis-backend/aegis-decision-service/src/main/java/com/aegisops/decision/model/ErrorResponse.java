package com.aegisops.decision.model;

public record ErrorResponse(
    String errorCode,
    String errorMessage,
    boolean retryable,
    String traceId
) {
}