package com.aegisops.decision.model;

public record DecisionRecord(
    String decisionId,
    String incidentId,
    String idempotencyKey,
    String decision,
    String reason,
    String operatorId,
    String traceId,
    String nextState,
    String createdAt
) {
}