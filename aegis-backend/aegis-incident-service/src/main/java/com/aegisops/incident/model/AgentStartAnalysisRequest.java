package com.aegisops.incident.model;

public record AgentStartAnalysisRequest(
    String traceId,
    String idempotencyKey,
    String incidentId,
    String policyProfile
) {
}
