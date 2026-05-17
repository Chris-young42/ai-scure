package com.aegisops.sdkgateway.model;

import java.util.List;

public record SdkInstanceRecord(
    String tenantId,
    String projectId,
    String instanceId,
    String sdkVersion,
    String language,
    List<String> capabilities,
    String accessToken,
    String expiresAt,
    String createdAt
) {
}