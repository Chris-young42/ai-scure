package com.aegisops.hookservice.model;

public record HookDeliveryResult(
    String hookEventId,
    boolean delivered,
    int attempts,
    String status
) {
}