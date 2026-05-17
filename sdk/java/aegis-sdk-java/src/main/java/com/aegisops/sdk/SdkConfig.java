package com.aegisops.sdk;

public record SdkConfig(
    String version,
    String tenantId,
    String projectId,
    String instanceId,
    String httpBaseUrl,
    String wsUrl,
    String instanceKey,
    String executionMode,
    double riskThreshold,
    String hookSecret
) {
}
