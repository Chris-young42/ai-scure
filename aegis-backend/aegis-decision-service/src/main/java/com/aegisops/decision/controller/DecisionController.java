package com.aegisops.decision.controller;

import com.aegisops.decision.model.DecisionRequest;
import com.aegisops.decision.model.DecisionResponse;
import com.aegisops.decision.model.ErrorResponse;
import com.aegisops.decision.service.DecisionService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/decisions")
public class DecisionController {

    private final DecisionService decisionService;

    public DecisionController(DecisionService decisionService) {
        this.decisionService = decisionService;
    }

    @PostMapping("/incident/{incidentId}")
    public ResponseEntity<?> submitDecision(
        @PathVariable("incidentId") String incidentId,
        @RequestBody DecisionRequest request,
        @RequestHeader(value = "xTraceId", required = false) String traceId,
        @RequestHeader(value = "xIdempotencyKey", required = false) String idempotencyKey
    ) {
        String resolvedTraceId = traceId == null || traceId.isBlank() ? UUID.randomUUID().toString() : traceId;
        String resolvedIdempotencyKey = idempotencyKey == null || idempotencyKey.isBlank()
            ? UUID.randomUUID().toString()
            : idempotencyKey;
        String normalizedDecision = request.decision() == null ? "" : request.decision().trim().toLowerCase();

        if (!normalizedDecision.equals("approve") && !normalizedDecision.equals("reject")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse(
                    "COMMON-400-001",
                    "decision must be approve or reject",
                    false,
                    resolvedTraceId
                )
            );
        }

        DecisionResponse decisionResponse = decisionService.submitDecision(
            incidentId,
            resolvedTraceId,
            resolvedIdempotencyKey,
            request
        );
        return ResponseEntity.ok(decisionResponse);
    }
}
