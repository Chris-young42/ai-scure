# AegisOps 核心数据模型（v1）

## 1. Incident

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| incidentId | string | PK, 全局唯一 | 事件主键 |
| source | string | not null | 告警来源（prometheus/sentry 等） |
| severity | string | not null | 严重级别（sev1/sev2/sev3） |
| status | string | not null | 生命周期状态 |
| summary | string | not null | 事件摘要 |
| createdAt | timestamp | not null | 创建时间 |
| updatedAt | timestamp | not null | 更新时间 |

状态建议：`created` -> `analyzing` -> `waitingApproval` -> `deploying` -> `resolved` / `rolledBack` / `failed`

## 2. Evidence

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| evidenceId | string | PK | 证据主键 |
| incidentId | string | FK -> Incident | 所属事件 |
| evidenceType | string | not null | 证据类型（log/metric/trace/sql） |
| referenceUri | string | not null | 外部引用地址 |
| checksum | string | nullable | 完整性校验 |
| collectedAt | timestamp | not null | 采集时间 |

## 3. DecisionLog（Append-Only）

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| decisionId | string | PK | 决策记录主键 |
| incidentId | string | FK -> Incident | 所属事件 |
| traceId | string | indexed, not null | 链路追踪ID |
| actorType | string | not null | 执行主体（system/agent/human） |
| actionType | string | not null | 动作类型（analyze/propose/approve/deploy/rollback） |
| rationale | text | not null | 决策依据 |
| createdAt | timestamp | not null | 记录时间 |

约束：禁止 update/delete，仅允许 insert。

## 4. ActionRun

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| actionRunId | string | PK | 执行实例ID |
| incidentId | string | FK -> Incident | 所属事件 |
| actionType | string | not null | 执行动作 |
| executor | string | not null | 执行器（control/agent/manual） |
| status | string | not null | running/succeeded/failed/cancelled |
| idempotencyKey | string | indexed, not null | 幂等键 |
| startedAt | timestamp | not null | 开始时间 |
| endedAt | timestamp | nullable | 结束时间 |

## 5. RollbackRecord

| 字段名 | 类型 | 约束 | 说明 |
|---|---|---|---|
| rollbackId | string | PK | 回滚记录ID |
| incidentId | string | FK -> Incident | 所属事件 |
| releaseBatchId | string | not null | 关联灰度批次 |
| triggerReason | string | not null | 触发原因 |
| recoverySlo | string | not null | 恢复目标SLO |
| startedAt | timestamp | not null | 开始时间 |
| endedAt | timestamp | nullable | 结束时间 |
| result | string | not null | succeeded/failed |

## 6. 通用字段规范

- 命名统一小驼峰。
- 主键建议使用 `uuidV7`。
- 所有时间使用 UTC 存储，接口输出 ISO-8601。
- 所有写操作必须记录 `traceId` 与 `operatorId`（系统动作时 operatorId=system）。
