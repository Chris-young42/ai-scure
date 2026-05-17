package com.aegisops.sdkgateway.service;

import com.aegisops.sdkgateway.model.EventEnvelope;
import com.aegisops.sdkgateway.model.SdkConfigResponse;
import com.aegisops.sdkgateway.model.SdkInstanceRecord;
import com.aegisops.sdkgateway.model.SdkRegisterRequest;
import com.aegisops.sdkgateway.model.SdkRegisterResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class SdkGatewayService {

    private final Map<String, SdkInstanceRecord> instanceStore = new ConcurrentHashMap<>();
    private final Map<String, EventEnvelope> eventStoreByIdempotency = new ConcurrentHashMap<>();

    public SdkRegisterResponse register(SdkRegisterRequest request) {
        String instanceKey = buildInstanceKey(request.tenantId(), request.projectId(), request.instanceId());
        SdkInstanceRecord existing = instanceStore.get(instanceKey);
        if (existing != null) {
            return new SdkRegisterResponse(existing.accessToken(), existing.expiresAt(), "/sdk/v1/channel");
        }

        String accessToken = UUID.randomUUID().toString();
        String expiresAt = Instant.now().plus(2, ChronoUnit.HOURS).toString();
        SdkInstanceRecord record = new SdkInstanceRecord(
            request.tenantId(),
            request.projectId(),
            request.instanceId(),
            request.sdkVersion(),
            request.language(),
            request.capabilities(),
            accessToken,
            expiresAt,
            Instant.now().toString()
        );
        instanceStore.put(instanceKey, record);
        return new SdkRegisterResponse(accessToken, expiresAt, "/sdk/v1/channel");
    }

    public SdkConfigResponse fetchConfig(String tenantId, String projectId, String instanceId) {
        String key = buildInstanceKey(tenantId, projectId, instanceId);
        if (!instanceStore.containsKey(key)) {
            return null;
        }
        return new SdkConfigResponse(tenantId, projectId, instanceId, "semiAuto", 0.7, true, 30);
    }

    public boolean publishEvent(EventEnvelope eventEnvelope) {
        if (eventEnvelope.idempotencyKey() == null || eventEnvelope.idempotencyKey().isBlank()) {
            return false;
        }
        eventStoreByIdempotency.putIfAbsent(eventEnvelope.idempotencyKey(), eventEnvelope);
        return true;
    }

    private String buildInstanceKey(String tenantId, String projectId, String instanceId) {
        return tenantId + ":" + projectId + ":" + instanceId;
    }
}