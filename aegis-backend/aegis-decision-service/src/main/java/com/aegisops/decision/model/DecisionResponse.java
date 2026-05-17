package com.aegisops.decision.model;

public record DecisionResponse(
    String incidentId,
    String decision,
    String nextState,
    String traceId,
    String acceptedAt
) {
}