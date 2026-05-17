package com.aegisops.sdkgateway.model;

public record EventAckResponse(
    String eventId,
    String traceId,
    boolean accepted,
    String status
) {
}