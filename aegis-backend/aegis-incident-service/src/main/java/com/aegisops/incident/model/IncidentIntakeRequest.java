package com.aegisops.incident.model;

public record IncidentIntakeRequest(
    String source,
    String severity,
    String summary,
    String policyProfile
) {
}
