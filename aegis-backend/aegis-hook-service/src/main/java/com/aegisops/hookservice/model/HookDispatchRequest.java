package com.aegisops.hookservice.model;

import java.util.Map;

public record HookDispatchRequest(
    String hookEventId,
    String hookType,
    String targetUrl,
    String secret,
    String tenantId,
    String projectId,
    String traceId,
    Map<String, Object> payload
) {
}