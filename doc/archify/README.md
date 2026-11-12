# CampusRepair 图解索引（archify 生成）

这 5 个页面都是**独立的单文件 HTML**，双击就能在浏览器打开：无外部依赖、无网络请求，支持缩放拖拽、明暗主题、引导视图（页内按钮高亮某条链路）。

- 证据基线：`7f6649519badb633dc513bd43f476f3a56eb2fb7`（`fix(campus-repair): 派单候选按当前画像过滤已关闭派单的维修员`）
- 每页都由 `archify finalize` 的四道门（validate / deliver / check / browser-check）把关，同目录下留了 `*.finalize.json`、`*.browser-check.json` 等回执
- 每个节点上的代码引用都指向上面那个提交的仓库相对路径与行号，可点开查看

## 建议阅读顺序

| # | 页面 | 回答的问题 | 文件 |
| - | ---- | ---------- | ---- |
| 1 | 系统总览（architecture） | 这个系统有哪几块？谁调用谁？AI 和 RAG 在哪一环？ | `architecture-system-overview-20261112-1830/system-overview.html` |
| 2 | 工单主流程（workflow） | 一张报修单从提交到完结，跨了哪几个角色、哪几个状态？ | `workflow-repair-ticket-20261112-1830/repair-workflow.html` |
| 3 | 工单状态机（lifecycle） | 7 个状态之间到底允许哪些迁移？退回和返工怎么回去？ | `lifecycle-ticket-status-20261112-1830/ticket-lifecycle.html` |
| 4 | 派单建议调用链（sequence） | 点一下"派单建议"，后端按什么顺序算分、AI 在哪一步介入？ | `sequence-dispatch-suggestion-20261112-1830/dispatch-suggestion.html` |
| 5 | RAG 检索与评测链路（dataflow） | 知识库怎么入库、怎么混合检索、怎么评测、怎么降级兜底？ | `dataflow-rag-pipeline-20261112-1830/rag-pipeline.html` |

## 每页的看点

**1. 系统总览** — 一个 Vue 管理/学生/维修员三端合一的 Web（Vite 5173）→ JWT 鉴权 → Spring Boot 3.5.8（8999）里的 6 个业务模块 → 三类存储（MySQL 20 表 / Milvus 2560 维 / RustFS S3）与两个外部 AI 服务（Ark 对话与 embedding、Bocha gte-rerank）。页内 4 个引导视图分别高亮：入口与鉴权、派单与 AI、知识库检索、存储与依赖。

**2. 工单主流程** — 5 条泳道（学生端 / 管理端 / 维修员端 / 后端服务与异步任务 / 异常与退回），主链路一路向右：提交报修 → 待审核 → 审核通过并派单 → 接单 → 提交维修结果 → 确认评价 → 完结后异步沉淀知识草稿；三条旁路（驳回 / 维修员退回 / 要求返工）只画方向，恢复动作写在节点说明里。

**3. 工单状态机** — 7 状态 10 条迁移，重点看 `TicketStateMachine.TRANSITIONS` 的 8 条表项：`ASSIGN` 与 `REJECT` 各有"待审核 / 已退回"两个来源，`RESUBMIT` 让驳回单回到待审核；`URGE`（催办）不是迁移。

**4. 派单建议调用链** — 7 个参与者、18 条消息、4 个时间段。核心是 `WorkerDispatchScoringService` 的 40/20/20/20 评分（技能/部门/负载/质量，返工退回扣分上限 15），取 Top3；AI 预分析只在**此前已落库**时作为建议叠加，接口本身不现场调用大模型。

**5. RAG 链路** — 语料 → 800 字切分（重叠 120）→ doubao embedding 2560 维入 Milvus → 关键词 bigram 与向量双路召回 → RRF（k=60）→ gte-rerank 重排（0.7 重排 + 0.3 RRF）→ 取 Top5 给大模型；日预算 20 万 token、80% 触发降级，最低档 `RULE_ONLY` 只走规则不调模型；评测集跑批结果落在 `rag_eval_run`。

## 重新生成

```bash
# 在 CampusRepair 目录下
SK=~/.dsh/profiles/desktop/node_modules/@tt-a1i/archify-dsh/skills/archify
node "$SK/bin/archify.mjs" finalize workflow \
  doc/archify/workflow-repair-ticket-20261112-1830/candidate.json \
  doc/archify/workflow-repair-ticket-20261112-1830/repair-workflow.html \
  --quality showcase --json --repo-root "$PWD"
```

五张图分别是 `architecture` / `workflow` / `lifecycle` / `sequence` / `dataflow` 五种 diagram_type，候选文件与产物同目录。

> 注：`rag.md`（仓库根目录）是未跟踪的教学稿，五张图都**没有**引用它，证据只来自已提交的 Java / SQL / yaml。
