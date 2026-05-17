package com.aegisops.sdkgateway.model;

import java.util.List;

public record SdkRegisterRequest(
    String tenantId,
    String projectId,
    String instanceId,
    String sdkVersion,
    String language,
    List<String> capabilities
) {
}