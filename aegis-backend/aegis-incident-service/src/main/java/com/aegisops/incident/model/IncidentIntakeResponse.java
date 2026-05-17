package com.aegisops.incident.model;

public record IncidentIntakeResponse(
    String incidentId,
    String traceId,
    String idempotencyKey,
    String analysisTaskId,
    String status
) {
}
