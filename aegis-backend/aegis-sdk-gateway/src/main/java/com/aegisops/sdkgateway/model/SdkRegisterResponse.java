package com.aegisops.sdkgateway.model;

public record SdkRegisterResponse(
    String accessToken,
    String expiresAt,
    String wsEndpoint
) {
}