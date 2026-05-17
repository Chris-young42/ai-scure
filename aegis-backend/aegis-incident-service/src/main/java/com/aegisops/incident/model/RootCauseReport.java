package com.aegisops.incident.model;

import java.util.List;

public record RootCauseReport(
    String incidentId,
    String traceId,
    String summary,
    List<RootCauseCandidate> candidates
) {
}