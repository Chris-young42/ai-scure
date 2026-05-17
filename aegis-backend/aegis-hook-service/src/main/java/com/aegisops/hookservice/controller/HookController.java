package com.aegisops.hookservice.controller;

import com.aegisops.hookservice.model.ErrorResponse;
import com.aegisops.hookservice.model.HookDeliveryResult;
import com.aegisops.hookservice.model.HookDispatchRequest;
import com.aegisops.hookservice.service.HookService;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/hook/v1")
public class HookController {

    private final HookService hookService;

    public HookController(HookService hookService) {
        this.hookService = hookService;
    }

    @PostMapping("/dispatch")
    public ResponseEntity<?> dispatch(@RequestBody HookDispatchRequest request) throws JsonProcessingException {
        if (isBlank(request.hookEventId()) || isBlank(request.targetUrl()) || isBlank(request.secret())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse("HOOK-400-001", "hookEventId/targetUrl/secret are required", false, UUID.randomUUID().toString())
            );
        }
        HookDeliveryResult result = hookService.dispatch(request);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/dead-letter/count")
    public Map<String, Integer> deadLetterCount() {
        return Map.of("deadLetterCount", hookService.deadLetterCount());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}