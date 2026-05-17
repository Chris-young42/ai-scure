# Aegis SDK 协议规范（v1）

## 1. 目标

- 企业仅配置 SDK 即可接入 AegisOps 控制面。
- SDK 与平台通信统一使用 HTTP + WebSocket。
- 事件通知使用 Aegis 自研 Webhook（非第三方）。

## 2. 通信总览

- 管理面：HTTP（注册、拉配置、上报、回执）
- 控制面：WS（实时指令、策略热更新、紧急回滚）
- Hook 面：AegisHook（签名、重试、死信）

## 3. 通用消息封装（Envelope）

```json
{
  "version": "v1",
  "tenantId": "tenant-a",
  "projectId": "payment-service",
  "instanceId": "inst-01",
  "eventId": "evt-uuid",
  "traceId": "trace-uuid",
  "idempotencyKey": "idem-uuid",
  "messageType": "incident.alert",
  "timestamp": "2026-05-17T08:00:00Z",
  "payload": {}
}
```

约束：
- `eventId` 全局唯一。
- `idempotencyKey` 用于去重。
- `traceId` 全链路透传。

## 4. HTTP API

### 4.1 注册

- `POST /sdk/v1/register`
- Request payload 示例：
```json
{
  "tenantId": "tenant-a",
  "projectId": "payment-service",
  "instanceId": "inst-01",
  "sdkVersion": "0.1.0",
  "language": "java",
  "capabilities": ["http", "ws", "aegisHook"]
}
```
- Response：
```json
{
  "accessToken": "jwt",
  "expiresAt": "2026-05-17T10:00:00Z",
  "wsEndpoint": "wss://aegis.example.com/sdk/v1/channel"
}
```

### 4.2 配置拉取

- `GET /sdk/v1/config?tenantId=...&projectId=...&instanceId=...`
- 返回策略阈值、采集项、执行模式。

### 4.3 事件上报

- `POST /sdk/v1/events`
- Body: Envelope
- 语义：幂等写入，重复消息返回相同 ack。

### 4.4 指令结果回传

- `POST /sdk/v1/command-result`
- Body 示例：
```json
{
  "commandId": "cmd-uuid",
  "traceId": "trace-uuid",
  "status": "succeeded",
  "result": {
    "summary": "rollback finished"
  }
}
```

### 4.5 AegisHook 回执

- `POST /sdk/v1/webhook/ack`
- Body：
```json
{
  "hookEventId": "hook-uuid",
  "status": "ack",
  "reason": "executed"
}
```

## 5. WebSocket 协议

- Endpoint: `WS /sdk/v1/channel`
- Header: `Authorization: Bearer <token>`

消息类型：
- `heartbeat.ping` / `heartbeat.pong`
- `command.dispatch`
- `policy.refresh`
- `incident.escalate`
- `rollback.trigger`

`command.dispatch` 示例：
```json
{
  "messageType": "command.dispatch",
  "commandId": "cmd-uuid",
  "traceId": "trace-uuid",
  "payload": {
    "action": "runValidation",
    "params": {
      "incidentId": "inc-uuid"
    }
  }
}
```

## 6. AegisHook（自研 webhook）

### 6.1 请求头

- `xAegisTenant`
- `xAegisTimestamp`
- `xAegisNonce`
- `xAegisSignature`

签名算法：
- `signature = HMAC_SHA256(secret, timestamp + nonce + body)`

### 6.2 Hook Payload

```json
{
  "hookEventId": "hook-uuid",
  "hookType": "fixProposal.ready",
  "tenantId": "tenant-a",
  "projectId": "payment-service",
  "traceId": "trace-uuid",
  "payload": {
    "incidentId": "inc-uuid",
    "riskScore": 0.72
  }
}
```

### 6.3 重试策略

- 1s, 2s, 4s, 8s, 16s
- 超过上限进入死信队列 `aegis_hook_dead_letter`

## 7. 错误码

- `SDK-400-001` 参数非法
- `SDK-401-001` token 无效
- `SDK-409-001` 幂等冲突
- `SDK-429-001` 限流
- `SDK-503-001` 平台不可用
- `SDK-504-001` 超时

## 8. 安全要求

- 强制 TLS。
- token 过期自动刷新。
- SDK 密钥轮换（建议 30 天）。
- 所有写操作必须携带 `traceId`。
