package com.aegisops.sdkgateway.model;

import java.util.Map;

public record CommandDispatchRequest(
    String tenantId,
    String projectId,
    String instanceId,
    String commandId,
    String action,
    Map<String, Object> params,
    String traceId
) {
}