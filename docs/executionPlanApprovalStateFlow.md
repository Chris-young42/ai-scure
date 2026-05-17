# 执行文档：审批接口与 Incident 状态流转（编码前）

## 1. 目标与范围

- 目标：在现有 `aegis-incident-service` + `aegis-decision-service` 基础上，补齐人工审批接口与 incident 状态机流转。
- 范围：
  - `aegis-decision-service`：新增审批 API（approve/reject）
  - `aegis-incident-service`：新增状态流转 API、状态查询、决策回写
  - 服务间调用：incident 调 decision（HTTP，后续可替换 gRPC）
  - 文档与最小测试：接口文档、状态机用例、编译校验

---

## 2. 分阶段执行计划

### Phase 0：契约冻结（先行）

- 交付物：审批与状态流转接口契约（请求/响应/错误码）
- 动作：
  - 定义 `xTraceId`、`xIdempotencyKey` 必填策略
  - 定义审批结果：`approve` / `reject`
  - 定义状态机合法迁移矩阵
- 完成标准：
  - 文档评审通过
  - 接口字段命名全部小驼峰

### Phase 1：Decision Service 审批接口

- 交付物：审批 controller + service + model
- API：
  - `POST /api/v1/decisions/incident/{incidentId}`
  - body: `decision`, `reason`, `operatorId`
- 行为：
  - 幂等键命中返回历史结果
  - 非法 decision 返回 400
- 完成标准：
  - 本服务编译通过
  - 单接口本地可调用

### Phase 2：Incident Service 状态机流转

- 交付物：状态流转逻辑与读接口
- API：
  - `POST /api/v1/incidents/{incidentId}/transition`
  - `GET /api/v1/incidents/{incidentId}`（增强）
- 状态机（v1）：
  - `created -> analyzing -> waitingApproval -> deploying -> resolved`
  - `deploying -> rolledBack`
  - `* -> failed`（受控失败态）
- 约束：
  - 非法迁移返回 422
  - 每次迁移记录 `updatedAt` 和 `traceId`
- 完成标准：
  - 合法迁移成功
  - 非法迁移被拒绝

### Phase 3：服务联动（Incident 调用 Decision）

- 交付物：incident->decision 调用链路
- API 编排：
  - `incident` 接收人工决策请求后转发到 `decision`
  - 根据 `approve/reject` 推进 incident 状态：
    - `approve`: `waitingApproval -> deploying`
    - `reject`: `waitingApproval -> failed`
- 完成标准：
  - 一次请求完成审批 + 状态变更
  - traceId 全链路透传

### Phase 4：审计与错误码标准化

- 交付物：最小决策日志（内存态）+ 错误结构统一
- 要点：
  - 错误体至少包含：`errorCode`, `errorMessage`, `retryable`, `traceId`
  - 审计字段：`incidentId`, `operatorId`, `decision`, `reason`, `timestamp`
- 完成标准：
  - 关键路径均返回标准错误体
  - 审批动作可追溯

### Phase 5：测试与验收

- 交付物：最小验收脚本（curl）+ 编译验证
- 测试点：
  - 正常流：intake -> waitingApproval -> approve -> deploying
  - 拒绝流：intake -> waitingApproval -> reject -> failed
  - 非法状态迁移
  - 幂等重复请求
- 完成标准：
  - `aegis-incident-service` / `aegis-decision-service` 编译通过
  - 验收脚本可复现

---

## 3. 接口草案（v1）

### 3.1 Decision Service

- `POST /api/v1/decisions/incident/{incidentId}`
- Request
```json
{
  "decision": "approve",
  "reason": "sandbox validation passed",
  "operatorId": "u12345"
}
```
- Response
```json
{
  "incidentId": "...",
  "decision": "approve",
  "nextState": "deploying",
  "traceId": "...",
  "acceptedAt": "..."
}
```

### 3.2 Incident Service

- `POST /api/v1/incidents/{incidentId}/approval`
- Request
```json
{
  "decision": "approve",
  "reason": "risk acceptable",
  "operatorId": "u12345"
}
```
- Response
```json
{
  "incidentId": "...",
  "previousState": "waitingApproval",
  "currentState": "deploying",
  "traceId": "..."
}
```

---

## 4. 数据模型增量（内存态 v1）

- IncidentRecord 增量字段：
  - `updatedAt`
  - `lastDecision`
  - `lastDecisionReason`
  - `lastOperatorId`
- DecisionRecord（decision service 内存态）：
  - `decisionId`, `incidentId`, `decision`, `reason`, `operatorId`, `traceId`, `createdAt`

---

## 5. 风险与控制

- 风险：状态机扩展时分支爆炸
  - 控制：集中 `StateTransitionValidator`
- 风险：重复审批导致状态错乱
  - 控制：幂等键 + 当前状态校验
- 风险：跨服务 trace 丢失
  - 控制：统一 header 常量与拦截器

---

## 6. 编码顺序（落地顺序）

1. 先改 `aegis-decision-service`（接口与模型）
2. 再改 `aegis-incident-service`（状态机与转发）
3. 最后补文档与验收脚本

---

## 7. 验收出口（本轮）

- 两服务编译通过
- 审批接口可调用
- incident 状态按规则流转
- 非法迁移返回标准错误
