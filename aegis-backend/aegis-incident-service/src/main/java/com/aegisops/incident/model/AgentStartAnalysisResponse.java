package com.aegisops.incident.model;

public record AgentStartAnalysisResponse(
    String traceId,
    String taskId,
    String acceptedAt,
    boolean accepted
) {
}
