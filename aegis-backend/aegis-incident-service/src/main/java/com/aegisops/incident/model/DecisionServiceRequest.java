package com.aegisops.incident.model;

public record DecisionServiceRequest(
    String decision,
    String reason,
    String operatorId
) {
}