package com.aegisops.incident.model;

public record ApprovalResponse(
    String incidentId,
    String previousState,
    String currentState,
    String traceId
) {
}