# AegisOps 错误码字典（v1）

## 1. 设计原则

- 错误码格式：`<domain>-<httpStatus>-<serial>`，示例：`CONTROL-400-001`
- 错误响应结构：`errorCode`、`errorMessage`、`retryable`、`traceId`、`timestamp`
- 所有接口必须回传 `traceId`
- 可重试错误仅限瞬时故障或下游不可用

## 2. 通用错误码

| errorCode | HTTP / gRPC 映射 | retryable | 说明 |
|---|---|---|---|
| COMMON-400-001 | 400 / INVALID_ARGUMENT | false | 参数缺失或格式非法 |
| COMMON-401-001 | 401 / UNAUTHENTICATED | false | 未认证 |
| COMMON-403-001 | 403 / PERMISSION_DENIED | false | 权限不足 |
| COMMON-404-001 | 404 / NOT_FOUND | false | 资源不存在 |
| COMMON-409-001 | 409 / ALREADY_EXISTS | false | 幂等冲突或重复创建 |
| COMMON-422-001 | 422 / FAILED_PRECONDITION | false | 状态不满足执行前置条件 |
| COMMON-429-001 | 429 / RESOURCE_EXHAUSTED | true | 限流或配额不足 |
| COMMON-500-001 | 500 / INTERNAL | true | 内部未分类错误 |
| COMMON-503-001 | 503 / UNAVAILABLE | true | 下游服务不可用 |
| COMMON-504-001 | 504 / DEADLINE_EXCEEDED | true | 请求超时 |

## 3. 控制面错误码

| errorCode | 场景 | retryable | 处理建议 |
|---|---|---|---|
| CONTROL-400-001 | incidentId 非法 | false | 修正请求后重试 |
| CONTROL-409-001 | idempotencyKey 已存在但 payload 不一致 | false | 使用新幂等键 |
| CONTROL-422-001 | Incident 状态不允许审批 | false | 刷新状态后操作 |
| CONTROL-503-001 | 工作流引擎不可用 | true | 指数退避重试 |

## 4. Agent 网关错误码

| errorCode | 场景 | retryable | 处理建议 |
|---|---|---|---|
| AGENT-400-001 | policyProfile 不存在 | false | 修正策略名 |
| AGENT-422-001 | Guard 拒绝高风险动作 | false | 走人工审批分支 |
| AGENT-503-001 | 工具链服务不可用（日志/K8s/SQL） | true | 降级后重试 |
| AGENT-504-001 | Agent 子任务执行超时 | true | 结合 taskStatus 轮询补偿 |

## 5. 重试语义

- 客户端只对 `retryable=true` 的错误执行自动重试。
- 重试必须携带相同 `idempotencyKey` 与 `traceId`。
- 默认重试策略：指数退避（1s, 2s, 4s），最多 3 次。
- 超过重试上限后进入人工介入或补偿工作流。

## 6. 幂等语义

- 幂等键作用域：`apiName + requester + idempotencyKey`。
- 首次请求成功后，重复请求返回相同业务结果与 `requestId`。
- 若同一幂等键对应不同 payload，返回 `CONTROL-409-001`。
