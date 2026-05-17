package com.aegisops.incident.model;

public record TransitionResponse(
    String incidentId,
    String previousState,
    String currentState,
    String traceId
) {
}