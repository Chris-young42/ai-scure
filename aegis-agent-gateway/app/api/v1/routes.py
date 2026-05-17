from datetime import datetime, timezone
import os
from uuid import uuid4

import httpx
from fastapi import APIRouter

from app.models.schemas import (
    FixProposal,
    FixProposalCallbackRequest,
    RootCauseCandidate,
    RootCauseReport,
    RootCauseReportCallbackRequest,
    StartIncidentAnalysisRequest,
    StartIncidentAnalysisResponse,
    TaskStatusResponse,
)

router = APIRouter()

TASK_STORE: dict[str, dict[str, str]] = {}
INCIDENT_SERVICE_BASE_URL = os.getenv("INCIDENT_SERVICE_BASE_URL", "http://127.0.0.1:8081")


@router.get("/health")
def health() -> dict[str, str]:
    return {"service": "aegis-agent-gateway", "status": "up"}


@router.post("/incidents/analysis", response_model=StartIncidentAnalysisResponse)
def start_incident_analysis(payload: StartIncidentAnalysisRequest) -> StartIncidentAnalysisResponse:
    now = datetime.now(timezone.utc).isoformat()
    task_id = str(uuid4())
    TASK_STORE[task_id] = {"taskStatus": "running", "traceId": payload.traceId}

    report = RootCauseReport(
        incidentId=payload.incidentId,
        traceId=payload.traceId,
        summary="Redis latency jitter caused upstream API p95 spike",
        candidates=[
            RootCauseCandidate(
                candidateId=str(uuid4()),
                title="Redis CPU saturation on primary node",
                confidence=0.86,
                evidenceRefs=[
                    "metric://redis/cpu/primary",
                    "log://api-gateway/timeout-errors",
                    "trace://checkout-service/p95-latency",
                ],
            )
        ],
    )

    proposal = FixProposal(
        incidentId=payload.incidentId,
        traceId=payload.traceId,
        changeSummary="Apply Redis connection pool limits and timeout fallback",
        riskScore=0.72,
        rollbackPlan="Rollback to previous config map version and restart deployment",
    )

    root_cause_payload = RootCauseReportCallbackRequest(report=report)
    proposal_payload = FixProposalCallbackRequest(proposal=proposal)
    try:
        with httpx.Client(timeout=3.0) as client:
            client.post(
                f"{INCIDENT_SERVICE_BASE_URL}/api/v1/incidents/{payload.incidentId}/reports/root-cause",
                json=root_cause_payload.model_dump(),
                headers={"xTraceId": payload.traceId},
            )
            client.post(
                f"{INCIDENT_SERVICE_BASE_URL}/api/v1/incidents/{payload.incidentId}/reports/fix-proposal",
                json=proposal_payload.model_dump(),
                headers={"xTraceId": payload.traceId},
            )
        TASK_STORE[task_id]["taskStatus"] = "succeeded"
    except Exception:
        TASK_STORE[task_id]["taskStatus"] = "failed"

    return StartIncidentAnalysisResponse(
        traceId=payload.traceId,
        taskId=task_id,
        acceptedAt=now,
        accepted=True,
    )


@router.get("/tasks/{taskId}", response_model=TaskStatusResponse)
def get_task_status(taskId: str, traceId: str) -> TaskStatusResponse:
    task = TASK_STORE.get(taskId)
    if task is None:
        return TaskStatusResponse(
            traceId=traceId,
            taskId=taskId,
            taskStatus="notFound",
            progressPercent=0,
        )

    task_status = task.get("taskStatus", "queued")
    progress_percent = 100 if task_status == "succeeded" else 0
    return TaskStatusResponse(
        traceId=traceId,
        taskId=taskId,
        taskStatus=task_status,
        progressPercent=progress_percent,
    )
