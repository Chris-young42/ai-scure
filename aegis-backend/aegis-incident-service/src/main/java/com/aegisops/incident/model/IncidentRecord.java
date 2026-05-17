package com.aegisops.incident.model;

public record IncidentRecord(
    String incidentId,
    String traceId,
    String idempotencyKey,
    String source,
    String severity,
    String summary,
    String policyProfile,
    String analysisTaskId,
    String status,
    String createdAt,
    String updatedAt,
    String lastDecision,
    String lastDecisionReason,
    String lastOperatorId
) {
}