package com.aegisops.sdk;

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
    Object payload
) {
}
