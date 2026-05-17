package com.aegisops.incident.model;

public record DecisionServiceResponse(
    String incidentId,
    String decision,
    String nextState,
    String traceId,
    String acceptedAt
) {
}