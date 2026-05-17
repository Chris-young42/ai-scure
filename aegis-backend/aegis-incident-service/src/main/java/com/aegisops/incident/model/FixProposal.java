package com.aegisops.incident.model;

public record FixProposal(
    String incidentId,
    String traceId,
    String changeSummary,
    double riskScore,
    String rollbackPlan
) {
}
