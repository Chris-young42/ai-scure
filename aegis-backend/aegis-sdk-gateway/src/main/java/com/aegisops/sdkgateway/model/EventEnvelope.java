package com.aegisops.sdkgateway.model;

import java.util.Map;

public record EventEnvelope(
    String version,
    String tenantId,
    String projectId,
    String instanceId,
    String eventId,
    String traceId,
    String idempotencyKey,
    String messageType,
    String timestamp,
    Map<String, Object> payload
) {
}