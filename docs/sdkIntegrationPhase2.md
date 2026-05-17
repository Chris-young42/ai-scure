# 第二批落地联调说明

## 新增服务

- SDK 网关：`aegis-sdk-gateway`（8083）
- Hook 服务：`aegis-hook-service`（8084）

## SDK 网关能力

- HTTP:
  - `POST /sdk/v1/register`
  - `GET /sdk/v1/config`
  - `POST /sdk/v1/events`
- WS:
  - `WS /sdk/v1/channel?instanceKey=<tenantId>:<projectId>:<instanceId>`
- 指令下发:
  - `POST /sdk/v1/commands/dispatch`

## Hook 服务能力

- `POST /hook/v1/dispatch`：签名 + 重试 + 死信
- `GET /hook/v1/dead-letter/count`：死信计数

## 快速联调

1. 启动后端
```bash
cd aegis-backend
mvn -pl aegis-sdk-gateway spring-boot:run
mvn -pl aegis-hook-service spring-boot:run
```

2. SDK 注册
```bash
curl -X POST http://127.0.0.1:8083/sdk/v1/register \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId":"tenant-a",
    "projectId":"payment-service",
    "instanceId":"inst-01",
    "sdkVersion":"0.1.0",
    "language":"node",
    "capabilities":["http","ws","aegisHook"]
  }'
```

3. 下发指令（需 SDK 建立 WS）
```bash
curl -X POST http://127.0.0.1:8083/sdk/v1/commands/dispatch \
  -H "Content-Type: application/json" \
  -d '{
    "tenantId":"tenant-a",
    "projectId":"payment-service",
    "instanceId":"inst-01",
    "commandId":"cmd-001",
    "action":"runValidation",
    "params":{"incidentId":"inc-001"},
    "traceId":"trace-001"
  }'
```
