package com.aegisops.sdkgateway.controller;

import com.aegisops.sdkgateway.model.CommandDispatchRequest;
import com.aegisops.sdkgateway.model.ErrorResponse;
import com.aegisops.sdkgateway.ws.SdkSessionRegistry;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sdk/v1/commands")
public class CommandController {

    private final SdkSessionRegistry sessionRegistry;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CommandController(SdkSessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    @PostMapping("/dispatch")
    public ResponseEntity<?> dispatch(@RequestBody CommandDispatchRequest request) throws JsonProcessingException {
        if (isBlank(request.tenantId()) || isBlank(request.projectId()) || isBlank(request.instanceId()) || isBlank(request.commandId())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse("SDK-400-001", "tenantId/projectId/instanceId/commandId are required", false, randomTraceId())
            );
        }

        String instanceKey = request.tenantId() + ":" + request.projectId() + ":" + request.instanceId();
        String payload = objectMapper.writeValueAsString(Map.of(
            "messageType", "command.dispatch",
            "commandId", request.commandId(),
            "traceId", request.traceId() == null ? randomTraceId() : request.traceId(),
            "timestamp", Instant.now().toString(),
            "payload", Map.of("action", request.action(), "params", request.params() == null ? Map.of() : request.params())
        ));

        boolean dispatched = sessionRegistry.dispatch(instanceKey, payload);
        if (!dispatched) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                new ErrorResponse("COMMON-404-001", "target sdk ws session not found", false, randomTraceId())
            );
        }

        return ResponseEntity.ok(Map.of("accepted", true, "instanceKey", instanceKey));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String randomTraceId() {
        return UUID.randomUUID().toString();
    }
}