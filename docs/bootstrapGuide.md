# Local Bootstrap

## Prerequisites

- JDK 21
- Maven 3.9+ (backend)
- Node.js 20+
- `uv` (agent gateway)

## One-Command Startup (Windows PowerShell)

```powershell
.\scripts\start-dev.ps1
```

Optional switches:

- `-SkipBackend`
- `-SkipHookService`
- `-SkipAgentGateway`
- `-SkipUi`

Logs are written to `.logs/dev/`.

## Run Backend Microservices

```bash
cd aegis-backend
mvn -pl aegis-incident-service spring-boot:run
mvn -pl aegis-decision-service spring-boot:run
mvn -pl aegis-sdk-gateway spring-boot:run
```

Environment:

- `NACOS_SERVER_ADDR` default `127.0.0.1:8848`
- `AGENT_GATEWAY_BASE_URL` default `http://127.0.0.1:8090`

## Run Agent Gateway

```bash
cd aegis-agent-gateway
uv run uvicorn app.main:app --reload --port 8090
```

## Run UI

```bash
cd aegis-ui
npm install
npm run dev
```

## MVP Closed Loop Check

```bash
curl -X POST http://127.0.0.1:8081/api/v1/incidents/intake \
  -H "Content-Type: application/json" \
  -d '{
    "source": "prometheus",
    "severity": "sev2",
    "summary": "redis latency spike",
    "policyProfile": "default"
  }'
```
