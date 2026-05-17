package com.aegisops.decision.model;

public record DecisionRequest(
    String decision,
    String reason,
    String operatorId
) {
}