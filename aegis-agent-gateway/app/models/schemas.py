from pydantic import BaseModel, Field


class StartIncidentAnalysisRequest(BaseModel):
    traceId: str = Field(min_length=1)
    idempotencyKey: str = Field(min_length=1)
    incidentId: str = Field(min_length=1)
    policyProfile: str = Field(min_length=1)


class StartIncidentAnalysisResponse(BaseModel):
    traceId: str
    taskId: str
    acceptedAt: str
    accepted: bool


class TaskStatusResponse(BaseModel):
    traceId: str
    taskId: str
    taskStatus: str
    progressPercent: int


class RootCauseCandidate(BaseModel):
    candidateId: str
    title: str
    confidence: float
    evidenceRefs: list[str]


class RootCauseReport(BaseModel):
    incidentId: str
    traceId: str
    summary: str
    candidates: list[RootCauseCandidate]


class RootCauseReportCallbackRequest(BaseModel):
    report: RootCauseReport


class FixProposal(BaseModel):
    incidentId: str
    traceId: str
    changeSummary: str
    riskScore: float
    rollbackPlan: str


class FixProposalCallbackRequest(BaseModel):
    proposal: FixProposal
