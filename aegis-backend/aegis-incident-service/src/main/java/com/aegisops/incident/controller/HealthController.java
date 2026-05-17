package com.aegisops.incident.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public class HealthController {

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("service", "aegis-incident-service", "status", "up", "timestamp", Instant.now().toString());
    }
}
