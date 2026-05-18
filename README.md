# AegisOps Monorepo

## Services

- `aegis-backend/aegis-incident-service`: Spring Boot + Spring Cloud Alibaba incident microservice
- `aegis-backend/aegis-decision-service`: Spring Boot + Spring Cloud Alibaba decision microservice
- `aegis-backend/aegis-sdk-gateway`: SDK access gateway (register/config/events)
- `aegis-backend/aegis-hook-service`: Spring Boot + Spring Cloud Alibaba hook service
- `aegis-agent-gateway`: Python FastAPI + LangChain/LangGraph gateway
- `aegis-ui`: Next.js + TypeScript + shadcn/ui frontend

## Contracts

- gRPC proto: `contracts/proto/controlAgent.proto`
- Requirement docs: `docs/`

## Backend Build

```bash
cd aegis-backend
mvn clean package
```

## Dev Startup

```powershell
.\scripts\start-dev.ps1
```

Logs: `.logs/dev/`

## Notes

- `aegis-control` is deprecated and replaced by `aegis-backend` microservices.
- Service discovery is configured with Nacos via Spring Cloud Alibaba.
