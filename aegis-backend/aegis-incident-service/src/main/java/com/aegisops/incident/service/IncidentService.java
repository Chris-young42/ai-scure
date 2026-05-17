package com.aegisops.incident.service;

import com.aegisops.incident.model.AgentStartAnalysisRequest;
import com.aegisops.incident.model.AgentStartAnalysisResponse;
import com.aegisops.incident.model.ApprovalRequest;
import com.aegisops.incident.model.ApprovalResponse;
import com.aegisops.incident.model.DecisionServiceRequest;
import com.aegisops.incident.model.DecisionServiceResponse;
import com.aegisops.incident.model.FixProposal;
import com.aegisops.incident.model.IncidentIntakeRequest;
import com.aegisops.incident.model.IncidentIntakeResponse;
import com.aegisops.incident.model.IncidentRecord;
import com.aegisops.incident.model.RootCauseReport;
import com.aegisops.incident.model.TransitionResponse;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class IncidentService {

    private static final Map<String, Set<String>> validTransitions = Map.of(
        "created", Set.of("analyzing", "failed"),
        "analyzing", Set.of("waitingApproval", "pendingApproval", "readyToDeploy", "failed"),
        "waitingApproval", Set.of("deploying", "failed"),
        "pendingApproval", Set.of("deploying", "failed"),
        "readyToDeploy", Set.of("deploying", "failed"),
        "deploying", Set.of("resolved", "rolledBack", "failed"),
        "resolved", Set.of(),
        "rolledBack", Set.of(),
        "failed", Set.of()
    );

    private final RestClient agentGatewayRestClient;
    private final RestClient decisionServiceRestClient;
    private final Map<String, IncidentRecord> incidentStore = new ConcurrentHashMap<>();
    private final Map<String, RootCauseReport> rootCauseReportStore = new ConcurrentHashMap<>();
    private final Map<String, FixProposal> fixProposalStore = new ConcurrentHashMap<>();

    public IncidentService(@Qualifier("agentGatewayRestClient") RestClient agentGatewayRestClient, @Qualifier("decisionServiceRestClient") RestClient decisionServiceRestClient) {
        this.agentGatewayRestClient = agentGatewayRestClient;
        this.decisionServiceRestClient = decisionServiceRestClient;
    }

    public IncidentIntakeResponse intakeIncident(IncidentIntakeRequest request, String traceId, String idempotencyKey) {
        String incidentId = UUID.randomUUID().toString();
        String now = Instant.now().toString();
        IncidentRecord initialRecord = new IncidentRecord(
            incidentId,
            traceId,
            idempotencyKey,
            request.source(),
            request.severity(),
            request.summary(),
            request.policyProfile(),
            "",
            "analyzing",
            now,
            now,
            "",
            "",
            ""
        );
        incidentStore.put(incidentId, initialRecord);

        AgentStartAnalysisResponse agentResponse = agentGatewayRestClient.post()
            .uri("/api/v1/incidents/analysis")
            .body(new AgentStartAnalysisRequest(traceId, idempotencyKey, incidentId, request.policyProfile()))
            .retrieve()
            .body(AgentStartAnalysisResponse.class);

        String analysisTaskId = agentResponse == null ? "" : agentResponse.taskId();
        IncidentRecord updated = new IncidentRecord(
            initialRecord.incidentId(),
            initialRecord.traceId(),
            initialRecord.idempotencyKey(),
            initialRecord.source(),
            initialRecord.severity(),
            initialRecord.summary(),
            initialRecord.policyProfile(),
            analysisTaskId,
            initialRecord.status(),
            initialRecord.createdAt(),
            Instant.now().toString(),
            initialRecord.lastDecision(),
            initialRecord.lastDecisionReason(),
            initialRecord.lastOperatorId()
        );
        incidentStore.put(incidentId, updated);

        return new IncidentIntakeResponse(
            updated.incidentId(),
            updated.traceId(),
            updated.idempotencyKey(),
            updated.analysisTaskId(),
            updated.status()
        );
    }

    public IncidentRecord getIncident(String incidentId) {
        return incidentStore.get(incidentId);
    }

    public RootCauseReport getRootCauseReport(String incidentId) {
        return rootCauseReportStore.get(incidentId);
    }

    public FixProposal getFixProposal(String incidentId) {
        return fixProposalStore.get(incidentId);
    }

    public TransitionResponse transitionIncident(String incidentId, String traceId, String targetState) {
        IncidentRecord current = incidentStore.get(incidentId);
        if (current == null) {
            return null;
        }
        validateTransition(current.status(), targetState);

        IncidentRecord updated = new IncidentRecord(
            current.incidentId(),
            traceId,
            current.idempotencyKey(),
            current.source(),
            current.severity(),
            current.summary(),
            current.policyProfile(),
            current.analysisTaskId(),
            targetState,
            current.createdAt(),
            Instant.now().toString(),
            current.lastDecision(),
            current.lastDecisionReason(),
            current.lastOperatorId()
        );
        incidentStore.put(incidentId, updated);
        return new TransitionResponse(incidentId, current.status(), targetState, traceId);
    }

    public ApprovalResponse approveIncident(String incidentId, String traceId, String idempotencyKey, ApprovalRequest request) {
        IncidentRecord current = incidentStore.get(incidentId);
        if (current == null) {
            return null;
        }
        if (!"waitingApproval".equals(current.status()) && !"pendingApproval".equals(current.status())) {
            throw new IllegalStateException("incident is not in waitingApproval or pendingApproval state");
        }

        DecisionServiceResponse decisionResponse = decisionServiceRestClient.post()
            .uri("/api/v1/decisions/incident/{incidentId}", incidentId)
            .header("xTraceId", traceId)
            .header("xIdempotencyKey", idempotencyKey)
            .body(new DecisionServiceRequest(request.decision(), request.reason(), request.operatorId()))
            .retrieve()
            .body(DecisionServiceResponse.class);

        if (decisionResponse == null || decisionResponse.nextState() == null || decisionResponse.nextState().isBlank()) {
            throw new IllegalStateException("decision response is invalid");
        }

        validateTransition(current.status(), decisionResponse.nextState());

        IncidentRecord updated = new IncidentRecord(
            current.incidentId(),
            traceId,
            current.idempotencyKey(),
            current.source(),
            current.severity(),
            current.summary(),
            current.policyProfile(),
            current.analysisTaskId(),
            decisionResponse.nextState(),
            current.createdAt(),
            Instant.now().toString(),
            request.decision(),
            request.reason(),
            request.operatorId()
        );
        incidentStore.put(incidentId, updated);

        return new ApprovalResponse(incidentId, current.status(), updated.status(), traceId);
    }

    public boolean receiveRootCauseReport(String incidentId, String traceId, RootCauseReport report) {
        IncidentRecord current = incidentStore.get(incidentId);
        if (current == null) {
            return false;
        }
        rootCauseReportStore.put(incidentId, report);

        IncidentRecord updated = new IncidentRecord(
            current.incidentId(),
            traceId,
            current.idempotencyKey(),
            current.source(),
            current.severity(),
            current.summary(),
            current.policyProfile(),
            current.analysisTaskId(),
            "analyzing",
            current.createdAt(),
            Instant.now().toString(),
            current.lastDecision(),
            current.lastDecisionReason(),
            current.lastOperatorId()
        );
        incidentStore.put(incidentId, updated);
        return true;
    }

    public boolean receiveFixProposal(String incidentId, String traceId, FixProposal proposal) {
        IncidentRecord current = incidentStore.get(incidentId);
        if (current == null) {
            return false;
        }
        fixProposalStore.put(incidentId, proposal);

        String targetState = proposal.riskScore() >= 0.7 ? "pendingApproval" : "readyToDeploy";
        validateTransition(current.status(), targetState);

        IncidentRecord updated = new IncidentRecord(
            current.incidentId(),
            traceId,
            current.idempotencyKey(),
            current.source(),
            current.severity(),
            current.summary(),
            current.policyProfile(),
            current.analysisTaskId(),
            targetState,
            current.createdAt(),
            Instant.now().toString(),
            current.lastDecision(),
            current.lastDecisionReason(),
            current.lastOperatorId()
        );
        incidentStore.put(incidentId, updated);
        return true;
    }

    private void validateTransition(String from, String to) {
        Set<String> candidates = validTransitions.getOrDefault(from, Set.of());
        if (!candidates.contains(to)) {
            throw new IllegalArgumentException("invalid status transition: " + from + " -> " + to);
        }
    }
}
