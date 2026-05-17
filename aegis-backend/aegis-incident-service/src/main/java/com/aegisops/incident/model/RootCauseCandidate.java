package com.aegisops.incident.model;

import java.util.List;

public record RootCauseCandidate(
    String candidateId,
    String title,
    double confidence,
    List<String> evidenceRefs
) {
}