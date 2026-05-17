package com.aegisops.decision.service;

import com.aegisops.decision.model.DecisionRecord;
import com.aegisops.decision.model.DecisionRequest;
import com.aegisops.decision.model.DecisionResponse;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class DecisionService {

    private final Map<String, DecisionRecord> decisionStoreByIdempotency = new ConcurrentHashMap<>();

    public DecisionResponse submitDecision(
        String incidentId,
        String traceId,
        String idempotencyKey,
        DecisionRequest request
    ) {
        DecisionRecord existing = decisionStoreByIdempotency.get(idempotencyKey);
        if (existing != null) {
            return new DecisionResponse(
                existing.incidentId(),
                existing.decision(),
                existing.nextState(),
                existing.traceId(),
                existing.createdAt()
            );
        }

        String normalizedDecision = request.decision() == null ? "" : request.decision().trim().toLowerCase();
        String nextState = switch (normalizedDecision) {
            case "approve" -> "deploying";
            case "reject" -> "failed";
            default -> "";
        };

        DecisionRecord decisionRecord = new DecisionRecord(
            UUID.randomUUID().toString(),
            incidentId,
            idempotencyKey,
            normalizedDecision,
            request.reason(),
            request.operatorId(),
            traceId,
            nextState,
            Instant.now().toString()
        );

        decisionStoreByIdempotency.put(idempotencyKey, decisionRecord);
        return new DecisionResponse(
            decisionRecord.incidentId(),
            decisionRecord.decision(),
            decisionRecord.nextState(),
            decisionRecord.traceId(),
            decisionRecord.createdAt()
        );
    }
}