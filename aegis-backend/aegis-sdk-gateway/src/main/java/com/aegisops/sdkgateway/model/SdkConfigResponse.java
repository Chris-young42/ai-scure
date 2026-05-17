package com.aegisops.sdkgateway.model;

public record SdkConfigResponse(
    String tenantId,
    String projectId,
    String instanceId,
    String executionMode,
    double riskThreshold,
    boolean enableAegisHook,
    int heartbeatIntervalSeconds
) {
}