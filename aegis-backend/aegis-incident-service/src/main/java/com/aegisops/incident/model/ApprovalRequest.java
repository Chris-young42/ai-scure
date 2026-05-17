package com.aegisops.incident.model;

public record ApprovalRequest(
    String decision,
    String reason,
    String operatorId
) {
}