package com.aegisops.sdkgateway.controller;

import com.aegisops.sdkgateway.model.ErrorResponse;
import com.aegisops.sdkgateway.model.EventAckResponse;
import com.aegisops.sdkgateway.model.EventEnvelope;
import com.aegisops.sdkgateway.model.SdkConfigResponse;
import com.aegisops.sdkgateway.model.SdkRegisterRequest;
import com.aegisops.sdkgateway.model.SdkRegisterResponse;
import com.aegisops.sdkgateway.service.SdkGatewayService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sdk/v1")
public class SdkGatewayController {

    private final SdkGatewayService sdkGatewayService;

    public SdkGatewayController(SdkGatewayService sdkGatewayService) {
        this.sdkGatewayService = sdkGatewayService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
        @RequestBody SdkRegisterRequest request,
        @RequestHeader(value = "xTraceId", required = false) String traceId
    ) {
        String resolvedTraceId = resolveTraceId(traceId);
        if (isBlank(request.tenantId()) || isBlank(request.projectId()) || isBlank(request.instanceId())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse("SDK-400-001", "tenantId/projectId/instanceId are required", false, resolvedTraceId)
            );
        }

        SdkRegisterResponse response = sdkGatewayService.register(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/config")
    public ResponseEntity<?> fetchConfig(
        @RequestParam("tenantId") String tenantId,
        @RequestParam("projectId") String projectId,
        @RequestParam("instanceId") String instanceId,
        @RequestHeader(value = "xTraceId", required = false) String traceId
    ) {
        String resolvedTraceId = resolveTraceId(traceId);
        SdkConfigResponse response = sdkGatewayService.fetchConfig(tenantId, projectId, instanceId);
        if (response == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ErrorResponse("COMMON-404-001", "sdk instance not registered", false, resolvedTraceId)
            );
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/events")
    public ResponseEntity<?> publishEvent(
        @RequestBody EventEnvelope eventEnvelope,
        @RequestHeader(value = "xTraceId", required = false) String traceId
    ) {
        String resolvedTraceId = resolveTraceId(traceId);
        if (isBlank(eventEnvelope.idempotencyKey()) || isBlank(eventEnvelope.eventId())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse("SDK-400-001", "eventId and idempotencyKey are required", false, resolvedTraceId)
            );
        }

        boolean accepted = sdkGatewayService.publishEvent(eventEnvelope);
        if (!accepted) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse("SDK-400-001", "invalid event envelope", false, resolvedTraceId)
            );
        }

        return ResponseEntity.ok(new EventAckResponse(eventEnvelope.eventId(), resolvedTraceId, true, "accepted"));
    }

    private String resolveTraceId(String traceId) {
        return isBlank(traceId) ? UUID.randomUUID().toString() : traceId;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
