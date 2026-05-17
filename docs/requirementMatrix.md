# AegisOps 需求矩阵（Requirement Matrix）

## 1. 文档信息

- 项目名称：AegisOps（Java 控制面 + Python Agent 工具链）
- 文档版本：v0.1
- 状态：Draft（待审批）
- 创建日期：2026-05-17
- 目标周期：12 周
- 适用范围：`aegis-backend/aegis-incident-service`、`aegis-backend/aegis-decision-service`、`aegis-agent-gateway`、`aegis-ui`、基础设施与观测体系

---


## 1.1 当前架构基线（2026-05-17）

- 后端已切换为微服务：`aegis-incident-service`、`aegis-decision-service`
- Agent 网关：`aegis-agent-gateway`（FastAPI + LangChain/LangGraph）
- 前端：`aegis-ui`（Next.js + TS）
- 当前通信：后端服务间与后端->agent 先使用 HTTP；gRPC 契约已保留在 `contracts/proto/controlAgent.proto`
## 2. 目标与成功标准

| 目标ID | 目标描述 | 量化指标 | 验收方式 |
|---|---|---|---|
| OBJ-01 | 线上故障闭环处置可跑通 | 真实故障注入场景端到端成功率 >= 95% | 集成测试 + 演示脚本 |
| OBJ-02 | 建立可复现评测基准 | 故障样本集 >= 50 | 样本库清单 + 回放脚本 |
| OBJ-03 | 输出可量化项目结果 | 产出 MTTR、自动修复成功率、误修复率、回滚率、单次成本 | 指标看板 + 报告导出 |
| OBJ-04 | 决策全链路可审计 | DecisionLog 完整率 100%，关键动作可追溯 | 审计抽检 + 数据一致性校验 |

---

## 3. 范围定义

### 3.1 In Scope

- Java 控制面：事件接入、流程编排、权限审计、审批发布、指标统计
- Python Agent 网关：多 Agent 调度、工具调用编排、统一任务接口
- Next.js UI：战情大盘、决策时间线、审批台、回滚台
- 基础设施：Kafka、Postgres、Redis、OTel、Prometheus、Grafana
- 测试体系：合约、集成、可靠性、验收场景

### 3.2 Out of Scope（本阶段不承诺）

- 多云跨区域高可用容灾（仅单区域高可用）
- 全自动无审批生产发布（高风险动作仍需人工审批）
- 企业级 IAM 深度集成（先预留接入接口）

---

## 4. 需求矩阵（功能 + 非功能 + 验收）

> 优先级：P0（必须），P1（重要），P2（可延后）


| ReqID | 类型 | 优先级 | 需求描述 | 责任服务 | 验收标准 | 关联测试 | 完成状态 |
|---|---|---|---|---|---|---|---|
| FR-001 | 功能 | P0 | 系统接收告警事件并创建 Incident | aegis-backend/aegis-incident-service | 告警入站后 3s 内创建 Incident 并返回 incidentId | IT-001 | 部分完成 |
| FR-002 | 功能 | P0 | Control 可发起 `StartIncidentAnalysis` | aegis-incident-service -> aegis-agent-gateway | 请求包含 idempotencyKey、traceId、policyProfile | CT-001, CT-002 | 部分完成 |
| FR-003 | 功能 | P0 | Agent 返回 `RootCauseReport` | aegis-agent-gateway -> aegis-incident-service | 至少 1 个根因候选，含 confidence 与 evidenceRefs | IT-002, AT-001 | 已完成(基础版) |
| FR-004 | 功能 | P0 | Agent 返回 `FixProposal` | aegis-agent-gateway -> aegis-incident-service | 必须包含 changeSummary、riskScore、rollbackPlan | IT-003, AT-002 | 开发中 |
| FR-005 | 功能 | P0 | Agent 返回 `ValidationReport` | aegis-agent-gateway -> aegis-incident-service | 包含测试通过率、压测指标、回归结论 | IT-003, RT-002 | 未开始 |
| FR-006 | 功能 | P0 | 高风险动作触发人工审批 | aegis-incident-service + aegis-decision-service + ui | riskScore 超阈值时状态置为 `pendingApproval` | IT-004, UAT-001 | 部分完成 |
| FR-007 | 功能 | P0 | 审批通过后执行灰度发布 | aegis-incident-service | 灰度步骤可追踪，失败自动停机 | IT-005 | 未开始 |
| FR-008 | 功能 | P0 | 灰度异常时自动回滚 | aegis-incident-service | 回滚触发后服务指标恢复到基线阈值内 | IT-006, UAT-003 | 未开始 |
| FR-009 | 功能 | P1 | UI 展示决策时间线 | ui | 时间线按 traceId 关联，事件顺序正确 | UAT-002 |
| FR-010 | 功能 | P1 | 审计日志可查询导出 | aegis-incident-service | 支持按 incidentId 导出完整 DecisionLog | IT-007 |
| FR-011 | 功能 | P1 | 支持工具链调用（日志/K8s/SQL） | agent-gateway | 工具调用失败可重试并降级 | RT-001 |
| FR-012 | 功能 | P1 | 指标统计与成本计算 | aegis-backend + observability | 可展示 MTTR、成功率、误修复率、成本 | IT-008 |
| NFR-001 | 非功能 | P0 | 幂等性 | aegis-incident-service + aegis-agent-gateway | 重复请求不产生重复动作 | CT-002, RT-003 |
| NFR-002 | 非功能 | P0 | 可追踪性 | 全链路 | 100% 核心请求携带 traceId | IT-009 |
| NFR-003 | 非功能 | P0 | 超时与错误码标准化 | aegis-incident-service + aegis-agent-gateway | 所有接口返回统一错误结构 | CT-003 |
| NFR-004 | 非功能 | P1 | 可观测性 | 全链路 | 关键流程有 logs/metrics/traces 三件套 | IT-010 |
| NFR-005 | 非功能 | P1 | 性能 | aegis-incident-service + aegis-agent-gateway | `StartIncidentAnalysis` p95 < 300ms（不含下游执行） | PT-001 |
| NFR-006 | 非功能 | P1 | 安全策略门禁 | guard | 高风险命令默认 deny，需审批 override | ST-001 |
| NFR-007 | 非功能 | P2 | 可扩展性 | gateway | 新 Agent 类型接入改动不超过 2 个模块 | DR-001 |

---

## 5. 核心数据模型需求

| ModelID | 模型 | 关键字段（小驼峰） | 约束 |
|---|---|---|---|
| DM-001 | Incident | incidentId, source, severity, status, createdAt, updatedAt | incidentId 全局唯一 |
| DM-002 | Evidence | evidenceId, incidentId, evidenceType, referenceUri, checksum, collectedAt | 必须关联 incidentId |
| DM-003 | DecisionLog | decisionId, incidentId, traceId, actorType, actionType, rationale, createdAt | 不可篡改（append-only） |
| DM-004 | ActionRun | actionRunId, incidentId, actionType, executor, status, startedAt, endedAt | 可重试且幂等 |
| DM-005 | RollbackRecord | rollbackId, incidentId, triggerReason, recoverySlo, startedAt, endedAt, result | 必须可关联发布批次 |

---

## 6. 接口契约需求

### 6.1 Incident Service -> Agent Gateway（默认 gRPC，当前实现为HTTP）

| ApiID | 接口 | 入参要求 | 出参要求 | 错误语义 |
|---|---|---|---|---|
| API-001 | StartIncidentAnalysis | incidentId, evidenceRefs[], policyProfile, idempotencyKey, traceId | taskId, acceptedAt | INVALID_ARGUMENT, ALREADY_EXISTS, TIMEOUT |
| API-002 | GetTaskStatus | taskId, traceId | status, progress, lastUpdateAt | NOT_FOUND, TIMEOUT |
| API-003 | SubmitHumanDecision | incidentId, decision, reason, operatorId, traceId | accepted, nextState | INVALID_STATE, FORBIDDEN |

### 6.2 Agent Gateway -> Incident Service

| ApiID | 回传对象 | 必填字段 | 语义约束 |
|---|---|---|---|
| API-101 | RootCauseReport | incidentId, candidates[], confidence, evidenceRefs, traceId | candidates 按置信度降序 |
| API-102 | FixProposal | incidentId, changeSummary, riskScore, rollbackPlan, traceId | riskScore 取值 [0,1] |
| API-103 | ValidationReport | incidentId, testResults, loadMetrics, regressionConclusion, traceId | 结论必须可解释 |

---

## 7. Agent 职责矩阵

| AgentID | Agent 名称 | 输入 | 输出 | 关键约束 |
|---|---|---|---|---|
| AG-001 | planner | incident + policy | subTasks + toolPlan | 不直接执行高风险动作 |
| AG-002 | investigator | logs/metrics/traces | rootCauseCandidates | 证据链必须可追溯 |
| AG-003 | fixer | rootCause + code/config context | fixProposal | 输出需 PR-ready |
| AG-004 | verifier | fixProposal + sandbox env | validationReport | 包含回归与压测门禁 |
| AG-005 | guard | actionIntent + policy | allow/deny + reason | deny 优先，人工审批兜底 |

---

## 8. 12 周里程碑与需求映射

| 周期 | 里程碑 | 交付物 | 覆盖需求 |
|---|---|---|---|
| W1-W2 | 项目骨架与通信打通 | 三服务脚手架 + 基础观测 | FR-001, FR-002, NFR-002 |
| W3-W4 | Incident 流程编排 MVP | 告警到分析回传闭环 | FR-003, API-001~003 |
| W5-W6 | 工具链接入与根因报告 | RootCauseReport 稳定产出 | FR-011, AG-002 |
| W7-W8 | 修复建议 + 沙箱验证 + 审批页 | FixProposal/ValidationReport + UI 审批 | FR-004~006 |
| W9-W10 | 灰度与回滚 + 审计强化 | 自动回滚链路 + 审计导出 | FR-007~010, NFR-001 |
| W11 | 评测与基准跑分 | 50+ 样本集 + 指标报告 | OBJ-02, OBJ-03 |
| W12 | 演示收口 | Demo 脚本 + 架构文档 + 简历量化描述 | OBJ-01~04 |

---

## 9. 测试矩阵

| TestID | 测试类型 | 目标 | 通过标准 |
|---|---|---|---|
| CT-001 | 合约测试 | gRPC schema 校验 | 请求/响应字段与版本一致 |
| CT-002 | 合约测试 | 幂等与重试语义 | 重试不重复执行副作用 |
| CT-003 | 合约测试 | 错误码标准化 | 错误码映射与文档一致 |
| IT-001 | 集成测试 | 告警入站到 Incident 创建 | 时延和状态满足阈值 |
| IT-002 | 集成测试 | 分析任务到根因回传 | 根因报告完整率 100% |
| IT-003 | 集成测试 | 修复建议与验证回传 | 报告字段完整且可解析 |
| IT-004 | 集成测试 | 审批分支 | 拒绝与通过分支行为正确 |
| IT-005 | 集成测试 | 灰度发布 | 灰度阶段可观测且可中断 |
| IT-006 | 集成测试 | 自动回滚 | 恢复基线指标在 SLO 内 |
| RT-001 | 可靠性测试 | 工具失败注入 | 降级与补偿有效 |
| RT-002 | 可靠性测试 | 超时注入 | 超时处理与告警正确 |
| RT-003 | 可靠性测试 | 重复消息注入 | 无重复副作用 |
| AT-001 | Agent 回归 | 根因 Top-K 命中率 | Top-3 命中率达到目标阈值 |
| AT-002 | Agent 回归 | 修复建议可执行率 | PR-ready 占比达到目标阈值 |
| UAT-001 | 验收测试 | 人工审批后发布 | 发布成功且全程可观测 |
| UAT-002 | 验收测试 | UI 决策链可视化 | 时间线完整且可过滤查询 |
| UAT-003 | 验收测试 | 故障放大自动回滚 | 触发及时并恢复基线 |

---

## 10. 验收门槛（Definition of Done）

| DoDID | 条目 | 门槛 |
|---|---|---|
| DOD-001 | 自动分析链路成功率 | >= 95% |
| DOD-002 | 审批后发布成功率 | >= 95% |
| DOD-003 | 回滚触发与恢复能力 | 100% 可触发，恢复达标率 >= 95% |
| DOD-004 | 审计完整性 | 关键动作日志覆盖率 100% |
| DOD-005 | 指标可复现 | 基准跑分可重复执行并输出一致口径 |

---

## 11. 风险与应对

| RiskID | 风险描述 | 影响 | 应对策略 |
|---|---|---|---|
| R-001 | 多语言契约漂移 | 高 | proto/schema 先行，CI 合约门禁 |
| R-002 | Agent 工具调用不稳定 | 高 | 超时、重试、断路器与降级策略 |
| R-003 | 高风险修复误执行 | 高 | guard 强制审批 + 沙箱验证门禁 |
| R-004 | 指标口径不一致 | 中 | 指标定义文档化 + 看板统一计算 |
| R-005 | 12周进度挤压 | 中 | P0 先行，P1 可裁剪，周度里程碑评审 |

---

## 12. Git 与工程规范（执行约束）

- 分支模型：`main` + `develop` + `feature/*` + `release/*` + `hotfix/*`
- 提交规范：Conventional Commits（示例：`feat(control): add incident intake api`）
- 命名规范：统一小驼峰；类名 PascalCase；常量 UPPER_SNAKE_CASE
- 代码质量：Java 使用 Spotless/Checkstyle，Python 使用 Ruff/Black，前端使用 ESLint/Prettier
- CI 门禁：单元测试、合约测试、静态扫描、镜像构建、SBOM 产出

---

## 13. 待审批项

| ItemID | 待确认项 | 推荐值 | 影响 |
|---|---|---|---|
| A-001 | Control 与 Agent 通信协议 | gRPC | 影响接口生成与网关实现 |
| A-002 | 工作流引擎 | Temporal | 影响编排与补偿机制 |
| A-003 | 前端 UI 组件体系 | shadcn/ui | 影响页面开发速度与一致性 |
| A-004 | 故障样本集来源 | 真实脱敏日志 + 合成注入 | 影响评测可信度 |
| A-005 | 发布策略 | 金丝雀灰度 + 自动回滚 | 影响演示主线与风险控制 |

---

## 14. 追踪关系（目标->需求->测试）

| TraceID | 目标 | 需求 | 测试 |
|---|---|---|---|
| TR-001 | OBJ-01 | FR-001~FR-008 | IT-001~IT-006, UAT-003 |
| TR-002 | OBJ-02 | FR-011, NFR-007 | AT-001, AT-002 |
| TR-003 | OBJ-03 | FR-012, NFR-004 | IT-008, PT-001 |
| TR-004 | OBJ-04 | FR-010, NFR-002 | IT-007, IT-009 |

---

## 15. 下一步（审批后执行）

- 冻结接口 proto 与错误码字典（v1）
- 初始化三服务仓库结构与基础 CI
- 搭建最小可运行链路（告警 -> 分析任务 -> 报告回传）
