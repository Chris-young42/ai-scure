package com.aegisops.incident.controller;

import com.aegisops.incident.model.ApprovalRequest;
import com.aegisops.incident.model.ApprovalResponse;
import com.aegisops.incident.model.ErrorResponse;
import com.aegisops.incident.model.FixProposal;
import com.aegisops.incident.model.FixProposalCallbackRequest;
import com.aegisops.incident.model.IncidentIntakeRequest;
import com.aegisops.incident.model.IncidentIntakeResponse;
import com.aegisops.incident.model.IncidentRecord;
import com.aegisops.incident.model.RootCauseReport;
import com.aegisops.incident.model.RootCauseReportCallbackRequest;
import com.aegisops.incident.model.TransitionRequest;
import com.aegisops.incident.model.TransitionResponse;
import com.aegisops.incident.service.IncidentService;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PostMapping("/intake")
    public IncidentIntakeResponse intakeIncident(
        @RequestBody IncidentIntakeRequest request,
        @RequestHeader(value = "xTraceId", required = false) String traceId,
        @RequestHeader(value = "xIdempotencyKey", required = false) String idempotencyKey
    ) {
        String resolvedTraceId = traceId == null || traceId.isBlank() ? UUID.randomUUID().toString() : traceId;
        String resolvedIdempotencyKey = idempotencyKey == null || idempotencyKey.isBlank()
            ? UUID.randomUUID().toString()
            : idempotencyKey;
        return incidentService.intakeIncident(request, resolvedTraceId, resolvedIdempotencyKey);
    }

    @GetMapping("/{incidentId}")
    public ResponseEntity<IncidentRecord> getIncident(@PathVariable("incidentId") String incidentId) {
        IncidentRecord incidentRecord = incidentService.getIncident(incidentId);
        if (incidentRecord == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok(incidentRecord);
    }

    @GetMapping("/{incidentId}/reports/root-cause")
    public ResponseEntity<RootCauseReport> getRootCauseReport(@PathVariable("incidentId") String incidentId) {
        RootCauseReport report = incidentService.getRootCauseReport(incidentId);
        if (report == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok(report);
    }

    @PostMapping("/{incidentId}/reports/root-cause")
    public ResponseEntity<?> receiveRootCauseReport(
        @PathVariable("incidentId") String incidentId,
        @RequestBody RootCauseReportCallbackRequest callbackRequest,
        @RequestHeader(value = "xTraceId", required = false) String traceId
    ) {
        String resolvedTraceId = traceId == null || traceId.isBlank() ? UUID.randomUUID().toString() : traceId;
        boolean accepted = incidentService.receiveRootCauseReport(incidentId, resolvedTraceId, callbackRequest.report());
        if (!accepted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(
                "COMMON-404-001",
                "incident not found",
                false,
                resolvedTraceId
            ));
        }
        return ResponseEntity.ok(Map.of("accepted", true, "incidentId", incidentId, "traceId", resolvedTraceId));
    }

    @GetMapping("/{incidentId}/reports/fix-proposal")
    public ResponseEntity<FixProposal> getFixProposal(@PathVariable("incidentId") String incidentId) {
        FixProposal proposal = incidentService.getFixProposal(incidentId);
        if (proposal == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok(proposal);
    }

    @PostMapping("/{incidentId}/reports/fix-proposal")
    public ResponseEntity<?> receiveFixProposal(
        @PathVariable("incidentId") String incidentId,
        @RequestBody FixProposalCallbackRequest callbackRequest,
        @RequestHeader(value = "xTraceId", required = false) String traceId
    ) {
        String resolvedTraceId = traceId == null || traceId.isBlank() ? UUID.randomUUID().toString() : traceId;
        boolean accepted = incidentService.receiveFixProposal(incidentId, resolvedTraceId, callbackRequest.proposal());
        if (!accepted) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(
                "COMMON-404-001",
                "incident not found",
                false,
                resolvedTraceId
            ));
        }
        return ResponseEntity.ok(Map.of("accepted", true, "incidentId", incidentId, "traceId", resolvedTraceId));
    }

    @PostMapping("/{incidentId}/transition")
    public ResponseEntity<?> transitionIncident(
        @PathVariable("incidentId") String incidentId,
        @RequestBody TransitionRequest request,
        @RequestHeader(value = "xTraceId", required = false) String traceId
    ) {
        String resolvedTraceId = traceId == null || traceId.isBlank() ? UUID.randomUUID().toString() : traceId;
        try {
            TransitionResponse response = incidentService.transitionIncident(incidentId, resolvedTraceId, request.targetState());
            if (response == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(
                    "COMMON-404-001",
                    "incident not found",
                    false,
                    resolvedTraceId
                ));
            }
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(new ErrorResponse(
                "COMMON-422-001",
                ex.getMessage(),
                false,
                resolvedTraceId
            ));
        }
    }

    @PostMapping("/{incidentId}/approval")
    public ResponseEntity<?> approveIncident(
        @PathVariable("incidentId") String incidentId,
        @RequestBody ApprovalRequest request,
        @RequestHeader(value = "xTraceId", required = false) String traceId,
        @RequestHeader(value = "xIdempotencyKey", required = false) String idempotencyKey
    ) {
        String resolvedTraceId = traceId == null || traceId.isBlank() ? UUID.randomUUID().toString() : traceId;
        String resolvedIdempotencyKey = idempotencyKey == null || idempotencyKey.isBlank()
            ? UUID.randomUUID().toString()
            : idempotencyKey;
        try {
            ApprovalResponse response = incidentService.approveIncident(
                incidentId,
                resolvedTraceId,
                resolvedIdempotencyKey,
                request
            );
            if (response == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(
                    "COMMON-404-001",
                    "incident not found",
                    false,
                    resolvedTraceId
                ));
            }
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(new ErrorResponse(
                "COMMON-422-001",
                ex.getMessage(),
                false,
                resolvedTraceId
            ));
        }
    }
}
