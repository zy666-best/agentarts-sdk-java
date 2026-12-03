# FE2026112500229 AgentArts SDK适配标准UnionSDK 特性设计

> 特性编号：FE2026112500229
> 领域：AgentRun
> 迭代：SP2026112400279（27.0.0.B020）
> 发布计划：RP2026112400018（27.0.0）
> 设计范围：控制面 raw 通道（阶段一），覆盖 agentarts-sdk-java、agentarts-sdk-python 两仓

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:9-17 -->
<!-- @comment: 需求摘要给出特性编号、领域、迭代与发布计划，据此确定文档头部元信息 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:1-565 -->
<!-- @comment: 设计模板定义了全文九章结构与各章节必填要求，本文档按其章节顺序组织 -->
<!-- @source: skill:sdd-multi-feature-design -->
<!-- @comment: 该技能规定章节比对、详细设计深度与正向表述约束，据此确定文档写法 -->

# 1 需求分析

## 1.1 需求背景

AgentArts SDK 当前在控制面自行实现了大量请求组装、签名与响应解析逻辑，新增一个管理面 OpenAPI 需要同步编写调用方法、参数映射与返回拆包，维护成本随接口数量线性增长。

本特性要求 SDK 尽可能复用 unionSDK（huaweicloud-sdk 生成包）已经封装好的请求/响应类与 client 调用方法。
目标是使"新增管理面 OpenAPI"退化为"升级依赖版本号"这一单一动作，同时保证存量对外接口与数据面能力完全兼容。

需求来源为 Agent 平台会战 Agent 托管纵队的内部工程优化；需求价值在于降低控制面接口的长期维护成本、消除手写包装与上游契约之间的偏差，并让用户能够第一时间使用上游新发布的管理面能力。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:16-22 -->
<!-- @comment: 设计文档给出架构师五项目标，据此提炼需求来源、价值与"新增 API 成本最小"的核心诉求 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:51-61 -->
<!-- @comment: 需求摘要提炼了目标、方案与范围，据此明确本特性为控制面复用改造而非数据面改造 -->

需求场景自检如下：

| 场景分类 | 场景自检项 | 是否涉及（Y/N） | 备注说明 |
| --- | --- | --- | --- |
| 通用场景 | 是否涉及租户场景 | Y | SDK 为租户侧开发工具，本次改造涉及租户开发场景 |
| | 是否涉及平台管理面场景 | Y | 调用 AgentArts 管理面 OpenAPI |
| | 是否涉及跨云管理 | N | 仅访问华为云 AgentArts 管理面 |
| | 是否涉及跨Region管理 | N | 单 region 内 endpoint 解析 |
| | 是否涉及容灾（跨AZ/跨Region） | N | SDK 侧无状态，不承载容灾职责 |
| | 是否涉及白名单受限发布 | N | 无灰度发布要求 |
| | 是否涉及特性开关 | N | raw 通道为新增能力，无需开关 |
| | 是否涉及去100.64 | N | 不涉及内部地址改造 |
| | 是否涉及大流量大负载 | N | SDK 客户端侧，无服务端负载 |
| | 是否涉及依赖服务未上线或不同步上线 | Y | 依赖上游生成包版本先行发布 |
| | 是否涉及国密场景 | N | 沿用华为云 SDK 默认 TLS 与签名 |
| | 是否涉及密评4场景 | N | 不涉及密码应用改造 |
| | 是否涉及SM云 | N | 不涉及 |
| | 是否涉及G/R解耦场景 | N | 不涉及 |
| | 是否涉及Landingzone场景 | N | 不新增 IAM action |
| | 是否涉及新增使用租户身份调用其他服务接口 | N | 不涉及新增外部服务接口 |
| | 是否涉及Serverless场景 | N | 不涉及 |
| | 是否涉及硬件选型 | N | 纯软件 SDK |
| | 是否涉及商业模式 | N | 不新增 offering/license |
| | 是否涉及API开放 | N | 不新增对外 REST API，仅新增 SDK 调用入口 |
| | 是否涉及十统一对接 | N | 不涉及 |
| | 是否涉及非标场景 | N | 不涉及 |
| | 是否涉及伙伴云去"Huawei"标识 | N | 不涉及 |
| | 是否涉及AI | N | 不涉及模型能力 |
| | 是否涉及夏令时 | N | 不涉及时间语义 |
| 部署/升级场景 | 是否涉及新增微服务节点 | N | SDK 无服务端节点 |
| | 是否涉及数据同步/迁移 | N | 无数据存储 |
| | 是否涉及兼容低版本业务实例 | N | SDK 自身版本兼容 |
| | 是否涉及前后端版本配套 | N | 无前后端配套 |
| | 是否涉及依赖服务版本配套 | Y | 需与上游生成包版本配套 |
| | 是否涉及数据库表结构变化 | N | 无数据库 |
| | 是否涉及API接口兼容 | Y | 存量 façade 方法签名必须保持不变 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:9-54 -->
<!-- @comment: 模板列出通用与部署升级场景的自检项，据此逐项判定并填写本特性适用性 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:19-46 -->
<!-- @comment: 影响分析给出受影响模块与数据流向，据此判定管理面、租户身份、依赖版本配套等为 Y -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:207-216 -->
<!-- @comment: 兼容性边界说明存量方法与数据面不变，据此判定接口兼容项为 Y 且需重点约束 -->

## 1.2 需求场景分析

本特性面向两类使用者：

- SDK 使用方（应用开发者）：通过 `ControlPlaneClient` 直接调用上游生成的同步/异步 client，访问任意已发布的管理面 OpenAPI。
- SDK 维护方（框架开发者）：新增管理面 OpenAPI 时仅升级依赖版本，不再编写包装方法。

```mermaid
flowchart LR
  DEV["应用开发者"] -->|构造生成 Request| RAW["raw 通道<br/>ControlPlaneClient"]
  RAW -->|getSyncClient / sync_client| GEN["生成 client<br/>AgentArtsClient"]
  GEN -->|SDK-HMAC-SHA256| API["AgentArts 管理面 OpenAPI"]
  MAIN["SDK 维护方"] -->|仅升级版本号| DEP["huaweicloud-sdk 依赖"]
  DEP --> GEN
  LEGACY["存量调用方"] -->|签名不变| FACADE["façade 通道"]
  FACADE --> API
```

交付局点为华为云公有云（HC）与 HCS 同构部署：SDK 通过 region 与环境变量解析 endpoint，两种局点仅 endpoint 域名不同，功能无差异。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:58-62 -->
<!-- @comment: 模板要求以用例视角描述使用场景与交付局点差异，据此划分开发者与维护方两类角色 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:59-96 -->
<!-- @comment: 设计文档定义双通道与新增 API 流程，据此绘制角色与通道关系图 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:55-59 -->
<!-- @comment: 需求摘要列出多仓范围与明确不做项，据此界定交付局点与通道边界 -->

## 1.3 友商方案分析

对标对象：**阿里云 AgentCore SDK（Python）**。代码通过内网镜像 `pip download alibabacloud-agentcore-sdk`（0.1.11）拉取解包分析，详见 `.ai/description/competitor-alibaba-agentcore.md`。

**产品定位**：面向高代码 Agent 的运行时 SDK，导入名 `agentcore`，顶层仅导出 `AgentCore` / `AsyncAgentCore` / `BaseModel` / `RequestContext` / `current_context`，以"统一入口 + 资源访问器"提供能力。

<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/__init__.py:1-7 -->
<!-- @comment: 顶层导出符号体现统一入口设计，据此描述其产品定位 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/competitor-alibaba-agentcore.md:1-12 -->
<!-- @comment: 独立友商分析文档给出代码来源与定位，据此在本节引用 -->

**能力提供方式**：

| 维度 | 阿里云 AgentCore SDK | 本特性 AgentArts SDK |
|------|----------------------|----------------------|
| 控制面底座 | 复用生成 OpenAPI SDK `alibabacloud-agentcore20260804`（Darabonba） | 复用生成 `huaweicloud-sdk-agentarts` |
| 暴露形态 | 统一门面 + 资源访问器（`model`/`mcp`/`memory_store`/`knowledge_base`/`skills`） | raw 通道直出生成 client + 存量 façade |
| 资源解析 | 资源名 → descriptor（`resolve_model`/`resolve_mcp`） | 调用方直接传 ID/Request |
| 异步模型 | 异步优先 + 同步门面（AnyIO BlockingPortal） | 同步/异步双 client 分开暴露 |
| 数据面 | 自建 Gateway/MCP/Memory 客户端 + LiteLLM | 自研 BaseHTTPClient（V11/SSE/NDJSON/WS） |
| 框架适配 | LangChain/LangGraph/CrewAI/Google ADK/Pydantic AI/AgentScope | 暂无（后续可评估） |
| 容错 | 公网→VPC endpoint、OSS→internal 回退 | endpoint 环境变量覆盖 |

<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/controlplane/client.py:93-166 -->
<!-- @comment: 控制面复用生成 SDK 做 resolve_model/list_model_connections，据此填充控制面底座与资源解析行 -->
<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/client.py:134-468 -->
<!-- @comment: 统一门面与资源访问器、异步优先同步门面，据此填充暴露形态与异步模型行 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:285-534 -->
<!-- @comment: FE.md 首选方案与详细设计描述本特性 raw+façade 与自研数据面，据此对比 -->
<!-- @source: alibabacloud_agentcore_sdk-0.1.11/alibabacloud_agentcore_sdk-0.1.11.dist-info/METADATA:1-40 -->
<!-- @comment: 依赖与 extras 列出生成包、litellm 及框架适配，据此填充数据面与框架适配行 -->

**补充说明（逐项展开）**：

1. **"统一门面 + 资源访问器"是什么**：客户只创建一个入口对象 `AgentCore`，再通过方法按资源类型拿到对应客户端，而不是记住几十个 API 类。实际代码示例：

```python
from agentcore import AsyncAgentCore

async with AsyncAgentCore.auto() as core:          # 统一入口
    model = await core.model("my-conn", model="qwen-max")  # 资源访问器：模型
    resp = await model.invoke([{"role": "user", "content": "你好"}])

    mcp = await core.mcp("my-mcp")                 # 资源访问器：MCP
    tools = await mcp.tools()

    mem = core.memory_store("my-memory")           # 资源访问器：记忆库
    await mem.search_memories("历史偏好")
```

<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/client.py:260-303 -->
<!-- @comment: AsyncAgentCore.model 按资源名解析并返回 AsyncModelClient，据此编写统一入口+资源访问器示例 -->
<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/client.py:368-420 -->
<!-- @comment: mcp() 按名称解析并返回 AsyncMCPClient，据此补充 MCP 访问器示例 -->
<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/client.py:454-459 -->
<!-- @comment: memory_store() 返回 AsyncMemoryStore，据此补充记忆库访问器示例 -->

2. **"异步优先 + 同步门面"的优劣与建议**：
   - 优势：底层 IO 全异步，天然适合高并发与流式；同步门面通过 AnyIO `BlockingPortal` 把异步调用桥接给同步代码，兼顾两类用户。
   - 劣势：同步门面内部维护 portal、条件变量与活跃调用计数，实现复杂；异步/同步两套语义易出现行为差异；调试与异常栈更绕。
   - 建议：**阶段一不改**。本特性已分别暴露同步 `getSyncClient()` 与异步 `getAsyncClient()`，客户按需选择，已覆盖两种场景；统一异步优先门面属较大重构，留待后续评估。

<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/client.py:648-712 -->
<!-- @comment: AgentCore 同步门面通过 BlockingPortal 桥接异步实现，据此分析其实现成本与优劣 -->
<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/client.py:838-912 -->
<!-- @comment: close/_start 维护 portal、条件变量与活跃调用计数，据此说明同步门面复杂度 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:536-560 -->
<!-- @comment: 本特性已暴露同步/异步双 client，据此给出"阶段一不改"的建议 -->

3. **V11 / SSE / NDJSON / WS 名词解释**（数据面传输相关）：
   - **V11**：华为云 API 签名算法版本（签名版本 11，使用 AK/SK 做 HMAC-SHA256 派生签名），数据面请求按其计算签名。
   - **SSE（Server-Sent Events）**：服务端单向流式推送协议，用于流式返回模型输出。
   - **NDJSON（Newline Delimited JSON）**：每行一个独立 JSON 对象的流式格式，便于逐条解析。
   - **WS（WebSocket）**：全双工长连接协议，用于双向实时交互。
   这些都是**数据面自研栈**的传输能力，本次控制面改造不触碰。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:49-53 -->
<!-- @comment: 设计文档指出数据面共用底座含 V11 签名与 SSE/NDJSON/WS，据此解释各缩写含义 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:78-86 -->
<!-- @comment: FE.md 数据面描述列出传输协议，据此说明本次改造不涉及数据面 -->

4. **阿里云 SDK 的框架适配具体做了什么**：其 `integrations/` 目录为每个框架提供"事件转换 + 托管模型适配"两层适配：
   - 把框架内部事件（LangChain/LangGraph 的 callback、CrewAI 的 event、Google ADK 的 event、Pydantic AI 的 event、AgentScope 的 message）转换为 AgentCore 统一 `AgentEvent`（`_langchain_events.py`、`_crewai_events.py`、`_adk_events.py`、`_pydantic_events.py`、`_agentscope_events.py`）。
   - 提供 `managed_framework_provider` / `_resolve_framework_model`，让框架把模型调用路由到 AgentCore 托管模型（`integrations/common.py`）。
   本质是**生态接入适配层**，不是控制面能力，本特性不涉及。

<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/integrations/__init__.py:1-40 -->
<!-- @comment: integrations 目录聚合各框架适配入口，据此说明框架适配的组织方式 -->
<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/integrations/common.py:1-60 -->
<!-- @comment: common.py 定义 Tool 与托管模型 provider，据此说明框架适配的两层职责 -->
<!-- @source: alibabacloud_agentcore_sdk-0.1.11/agentcore/integrations/_event_utils.py:1-40 -->
<!-- @comment: 事件工具把框架事件归一为统一事件，据此说明事件转换工作 -->

**结论**：

1. 阿里云同样以**生成 OpenAPI SDK 作为控制面底座**，与本次"raw 通道复用生成 client"方向一致，验证了方案的行业通用性。
2. 阿里在 raw 之上多了一层**资源名解析**与**统一异步门面**，可作为本特性阶段二/后续的演进参考；阶段一保持"零包装"以最小化维护成本。
3. 阿里数据面用 LiteLLM 统一多模型，本特性数据面已有 V11/SSE/NDJSON/WS 自研栈，**不照搬**。
4. 框架适配（LangChain 等）与服务端（AG-UI/SSE）属生态差异化能力，不纳入本次范围。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/competitor-alibaba-agentcore.md:60-90 -->
<!-- @comment: 友商分析文档的对比与建议章节给出可借鉴/不照搬结论，据此汇总本节结论 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:24-41 -->
<!-- @comment: FE.md 方案演进与明确不做清单界定阶段一边界，据此确认"阶段一零包装"的取舍 -->

## 1.4 对现有功能影响分析

| 现有能力 | 影响 | 说明 |
| --- | --- | --- |
| 控制面 façade 方法 | 无影响 | 签名、重载、返回类型、异常类型保持不变 |
| 数据面传输 | 无影响 | V11 签名、SSE/NDJSON/WS、4 类 endpoint 未触碰 |
| `BaseHTTPClient` / `http_client.py` | 无影响 | 阶段一未拆栈 |
| 依赖版本 | 有影响 | Java 3.1.207→3.1.225，Python 3.1.197→3.1.224 |
| 模块结构 | 有影响 | Java 新增 `agentarts-sdk-controlplane` 模块 |
| 上层调用点 | 无影响 | 约 190 处调用无需改动 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:19-46 -->
<!-- @comment: 影响分析列出各模块影响类型与回归范围，据此汇总现有功能影响表 -->
<!-- @source: codespec/codebase-index/code-repository-index.yaml:1-70 -->
<!-- @comment: 代码仓索引登记四个仓库及其模块状态，据此确认工程影响面与新增/修改范围 -->

## 1.5 架构影响分析

结论：本特性影响 SDK 的模块组成与依赖版本，不改变系统架构元素、部署形态与数据面拓扑。

- 架构元素：新增 Java 模块 `agentarts-sdk-controlplane` 与 Python 模块 `control_plane_client.py`，均为库内组件，不引入新进程。
- 系统约束：控制面调用依赖上游生成包版本与 AgentArts 管理面 OpenAPI 可用性。
- 技术选型：复用 huaweicloud-sdk 生成包与 huaweicloud-sdk-core 基础设施，不引入新三方件。
- 可靠可用：SDK 无状态，可靠性由上游 SDK 重试与超时机制承载。
- 安全隐私：沿用 AK/SK 与 SDK-HMAC-SHA256 签名，不新增凭据类型。
- 运维计费：无服务端资源，不涉及计费。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:76-78 -->
<!-- @comment: 模板要求给出架构影响结论并覆盖架构元素、约束、选型等检查点，据此组织结论 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/architecture-context-packet.yaml:11-66 -->
<!-- @comment: 架构上下文包给出派生组件、边界与不拥有项，据此判定影响范围仅限库内组件 -->

### 1.5.1 对规格影响分析

| 自检项 | 是否涉及（Y/N） | 影响说明 |
| --- | --- | --- |
| 是否涉及管理面资源规格变更 | N | SDK 无服务端资源 |
| 是否涉及业务面/数据面资源规格变更 | N | 数据面未改动 |
| 是否涉及管理容量规格变更 | N | 无容量概念 |
| 是否涉及性能规格变更 | N | 客户端调用，性能由上游 SDK 决定 |
| 是否涉及SLA指标变更 | N | 不改变服务 SLA |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:80-90 -->
<!-- @comment: 模板给出规格影响自检表，据此逐项判定本特性不涉及资源与 SLA 变更 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/architecture-context-packet.yaml:68-95 -->
<!-- @comment: 上下文包声明数据面不变量与无新进程，据此支撑规格不变结论 -->

### 1.5.2 版本兼容影响分析

| 类别 | 自检项 | 是否涉及（Y/N） | 影响说明 |
| --- | --- | --- | --- |
| 接口兼容 | 交付部署参数接口变更 | N | 无部署参数 |
| | 对外开放接口 API 变更 | N | 不新增 REST API |
| | 管理面对 console 开放接口变更 | N | 不涉及 |
| | 管理面接口 API 变更 | N | 仅消费管理面接口 |
| 硬件兼容 | CPU 架构或网卡兼容 | N | 纯 Java/Python 库 |
| 规格兼容 | 客户容量/规格变更 | N | 无规格概念 |
| 权限兼容 | 客户访问权限变更 | N | 沿用既有 AK/SK 权限 |
| 场景兼容 | 平台/租户场景兼容 | Y | raw 通道与 façade 并存，需保证互不干扰 |

兼容性约束：存量公开方法签名、重载、返回类型、异常类型一字不改；raw 通道为新增而非替换；依赖升版需通过存量回归。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:92-105 -->
<!-- @comment: 模板给出版本兼容自检表，据此逐项填写并突出场景兼容项 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:207-216 -->
<!-- @comment: 设计文档列出兼容性保证清单，据此形成兼容性约束条目 -->

### 1.5.3 技术选型

| 选型项 | 结论 | 依据 |
| --- | --- | --- |
| 请求/响应模型与 client | 复用 huaweicloud-sdk 生成包 | 零手写、随上游演进 |
| HTTP 与签名 | 复用 huaweicloud-sdk-core | 统一 SDK-HMAC-SHA256 |
| 凭据链 | 复用既有 `CredentialProviders` / `create_credential` | 与存量行为一致 |
| 聚合包 | 不使用 all/union 聚合包 | 避免引入 204 个服务依赖 |
| 动态代理 | 不采用 | 无法免除命名映射与响应拆包 |

未引入新的开源或三方组件，不涉及模型与 MCP 工具选型。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:107-113 -->
<!-- @comment: 模板要求给出技术选型与备选对比，据此以表格呈现关键选型结论 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:24-41 -->
<!-- @comment: 设计文档记录方案演进与"明确不做"项，据此形成选型依据 -->

### 1.5.4 其他架构影响分析

- 可靠可用：SDK 为无状态客户端，无单点；超时与重试由生成 client 的 `HttpConfig` 承载。
- 安全隐私：不新增凭据类型，凭据由环境变量或 profile 注入，不打印、不落盘。
- 运维：无新增服务端进程、无新增监控指标。
- 计费：无服务端资源消耗，不涉及计费项。

风险与后续：

> **BOM 是什么**：BOM（Bill of Materials，物料清单）是 Maven 的依赖版本管理文件，集中声明各依赖/模块的版本。使用方 `import` 我们的 BOM 后，无需各自写版本号，从而保证全仓依赖版本一致。
> **不一致的后果**：root POM 的 `huaweicloud-sdk.version` 已是 3.1.225，而 BOM 仍是 3.1.207 且未登记 `huaweicloud-sdk-agentarts`。使用方若只引 BOM，会拉到旧的 3.1.207，缺失 controlplane 依赖，导致编译失败或运行时类缺失（`NoClassDefFoundError`），且不同使用方可能拉到不同版本，出现版本漂移。

| 风险 | 等级 | 说明 | 应对 |
| --- | --- | --- | --- |
| 上游生成模型字段类型与服务端不一致 | 中 | Java 侧 `created_time` 声明为 String 而服务端返回整型，`temperature_bottom` 声明为 String 而服务端返回浮点，导致 2/4 ops 接口反序列化受阻（HTTP 均为 200） | 由上游生成包版本更新，raw 通道语义即直出上游类型，不在 SDK 侧做类型改写 |
| 依赖版本升级回归 | 中 | Java 3.1.207→3.1.225、Python 3.1.197→3.1.224 | 发布前执行存量回归验证 |
| BOM 版本属性不一致 | 低 | BOM 的 `huaweicloud-sdk.version` 仍为 3.1.207 且未登记 agentarts 生成包 | 发布前统一 BOM 版本并补登记 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:115-119 -->
<!-- @comment: 模板要求覆盖可靠、安全、运维、计费等检查点，据此逐项给出结论 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:189-203 -->
<!-- @comment: 设计文档记录 4 个 ops 接口实测与 Java 两处反序列化受阻原因，据此编写风险表首行 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:48-57 -->
<!-- @comment: 影响分析列出依赖升级回归与阶段二风险等级，据此填写风险表其余行 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-bom/pom.xml:33 -->
<!-- @comment: BOM 的 huaweicloud-sdk.version 属性为 3.1.207，据此识别版本一致性问题 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:48-57 -->
<!-- @comment: 影响分析识别凭据与密钥风险，据此补充安全隐私说明 -->

## 1.6 名词解析

| 名词 | 解释 |
| --- | --- |
| unionSDK | huaweicloud-sdk 系列生成包，按服务生成 client 与 model |
| raw 通道 | 直接暴露上游生成 client 的调用通道，不做命名与返回形态转换 |
| façade 通道 | SDK 自有高层方法，保持历史命名、扁平参数与返回形态 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:121-125 -->
<!-- @comment: 模板要求列举名词解释，据此整理本特性涉及的核心术语 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/architecture-context-packet.yaml:68-95 -->
<!-- @comment: 上下文包定义控制面/数据面调用链与不变量，据此确定术语边界 -->

# 2 方案设计

## 2.1 约束

### 2.1.1 设计约束

- 依赖约束：控制面 raw 通道依赖 `huaweicloud-sdk-agentarts` 生成包与 `huaweicloud-sdk-core`。
- 版本约束：Java 使用单一变量 `huaweicloud-sdk.version`；Python 全族 huaweicloud 依赖统一版本下限。
- 形态约束：raw 通道直出上游类型，不保证跨上游版本的字段稳定性。
- 边界约束：数据面、`BaseHTTPClient`、存量 façade 方法不在本阶段改动范围。
- 网络约束：endpoint 默认由 region 推导，可通过 `AGENTARTS_CONTROL_ENDPOINT` 覆盖。
- 依赖一致性约束：root POM 的 `huaweicloud-sdk.version` 为 3.1.225，而 BOM 的同名属性仍为 3.1.207 且未登记 `huaweicloud-sdk-agentarts`。**BOM 是集中管理依赖版本的物料清单，使用方引入 BOM 后按其中版本解析依赖**；二者不一致会导致使用方拉到旧版本、缺失 controlplane 依赖，出现编译失败或 `NoClassDefFoundError`。因此发布前必须统一 BOM 版本并补登记，避免使用方版本漂移。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:131-135 -->
<!-- @comment: 模板要求说明周边依赖与使用约束，据此列出依赖、版本、形态与边界约束 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:34-40 -->
<!-- @comment: 设计文档"明确不做"清单界定了改动边界，据此形成边界约束 -->

### 2.1.2 租户功能约束/依赖

| 功能约束维度 | 目的 | 考虑维度 | 是否涉及 | 约束描述 |
| --- | --- | --- | --- | --- |
| 购买选型阶段须知 | 购买选型说明 | 规格支持情况 | N | SDK 无购买规格 |
| | | 命名限制 | N | 无资源命名规则 |
| | | 安全限制 | Y | 需具备管理面 OpenAPI 调用权限 |
| 运维和使用须知 | 使用维护信息 | 与传统方案差异 | Y | raw 通道直接返回上游生成包的类型（如 `ListCoreRuntimesResponse`），不做字段重命名或结构归一化；字段形态随上游生成包版本演进 |
| | | 告警与运维指标差异 | N | SDK 无告警 |
| | | 使用建议 | Y | **优先推荐 raw 通道**（直接构造生成 Request 调用生成 client）；façade 通道仅作为存量 API 的兼容层，计划在后续版本下线 |
| 数据迁移和业务上云 | 迁移方案 | 与原有系统对接约束 | N | 无数据迁移 |
| 兼容性 | 版本兼容说明 | 兼容性说明 | Y | 存量方法不变，raw 通道随上游演进 |
| 配额类限制 | 配额说明 | 资源配额说明 | N | SDK 无配额 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:137-153 -->
<!-- @comment: 模板给出租户功能约束表结构与维度，据此逐项实例化填写 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:207-216 -->
<!-- @comment: 设计文档说明 raw 通道语义与稳定形态建议，据此填写使用建议与兼容性约束 -->

## 2.2 整体方案设计

### 2.2.1 首选方案设计

整体采用双通道架构：

- façade 通道：存量高层方法，保持命名、参数、返回与异常不变；作为兼容层，计划在后续版本下线。
- raw 通道：新增 `ControlPlaneClient`，直接持有并暴露上游生成的同步/异步 client。**raw 通道覆盖上游生成包的全部控制面 API（是 façade 存量方法的超集）**，因为生成包本身包含所有管理面 OpenAPI，存量 façade 的每个方法在生成 client 中都有对应方法。
- 数据面：完全保持自研栈，不参与本次改造。

> **为什么需要 `ControlPlaneClient` 这层**：上游生成 client 需要先装配 region、endpoint、凭据、SSL 与超时（Java 需 `ClientBuilder`，Python 需 `new_builder()`）。这层把"重复的装配代码"收敛为一次构造，向客户暴露已就绪的 sync/async client，避免每个使用者自行拼装出错；它不做任何 API 包装。

涉及部件与系统元素：

| 部件 | 系统元素 | 职责 |
| --- | --- | --- |
| agentarts-sdk-java | `agentarts-sdk-controlplane` 模块 | Java raw 通道 |
| agentarts-sdk-java | root pom / BOM | 模块注册与版本管理 |
| agentarts-sdk-python | `control_plane_client.py` | Python raw 通道 |
| agentarts-sdk-python | `pyproject.toml` / `uv.lock` | 依赖声明与锁定 |
| huaweicloud-sdk-java-v3 | `services/agentarts` | 上游 Java 生成包 |
| huaweicloud-sdk-python-v3 | `huaweicloud-sdk-agentarts` | 上游 Python 生成包 |
| AgentArts 管理面 | OpenAPI | 被调用方 |

跨仓 API 列表（方法 + 路径 + 复用状态 + ApiClient 类名）：

| 能力 | 语言 | 方法 | 路径 | 复用状态 | ApiClient 类名 |
| --- | --- | --- | --- | --- | --- |
| 查询运行时列表 | Java | `listCoreRuntimes` | GET `/v1/core/runtimes` | 上游已生成，直接复用 | `AgentArtsClient` |
| 查询运行时列表 | Python | `list_core_runtimes` | GET `/v1/core/runtimes` | 上游已生成，直接复用 | `AgentArtsClient` |

> 其余控制面方法（含 `/v1/ops/*`）同理，由上游生成包提供，raw 通道零包装透传，合计约 248 个生成方法。

整体调用时序：

```mermaid
sequenceDiagram
  autonumber
  participant U as 用户代码
  participant CP as ControlPlaneClient
  participant G as AgentArtsClient（生成）
  participant CORE as huaweicloud-sdk-core
  participant API as 管理面 OpenAPI
  U->>CP: new ControlPlaneClient(region)
  CP->>CP: 解析 region / endpoint / 凭据
  CP->>G: ClientBuilder.build()
  U->>CP: getSyncClient() / sync_client
  CP-->>U: 返回生成 client
  U->>G: listCoreRuntimes(request)
  G->>CORE: SDK-HMAC-SHA256 签名
  CORE->>API: GET /v1/core/runtimes
  API-->>CORE: 200 JSON
  CORE-->>G: 反序列化为生成 Response
  G-->>U: ListCoreRuntimesResponse
```

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:157-161 -->
<!-- @comment: 模板要求首选方案含整体流程图/时序图与子功能分解，据此给出部件表、API 列表与时序图 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:59-96 -->
<!-- @comment: 设计文档定义双通道架构与架构图，据此绘制整体方案与时序 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-controlplane/src/main/java/com/huaweicloud/agentarts/sdk/controlplane/ControlPlaneClient.java:26-90 -->
<!-- @comment: Java 实现展示 ClientBuilder 构建与 getSyncClient/getAsyncClient 暴露，据此填写 Java API 行 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:19-79 -->
<!-- @comment: Python 实现展示 sync_client/async_client 构建与注入，据此填写 Python API 行 -->
<!-- @source: huaweicloud-sdk-java-v3/services/agentarts/src/main/java/com/huaweicloud/sdk/agentarts/v1/AgentArtsMeta.java:1934-1942 -->
<!-- @comment: 生成包 Meta 定义 ListCoreRuntimes 的 GET /v1/core/runtimes 路径，据此填写路径列 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:189-203 -->
<!-- @comment: 设计文档记录 4 个 ops 接口实测路径与结果，据此补充 ops 类 API 行 -->

### 2.2.2 备选方案设计

| 方案 | 描述 | 优点 | 缺点 |
| --- | --- | --- | --- |
| 仅复用 model + region | 传输保留自研 | 改动小 | 新增 API 仍需手写包装，未达成成本最小 |
| 全量替换控制面 client 并保持 façade | 内部全部改走生成 client | 彻底统一 | 需为每个 API 做命名映射、参数别名、响应拆包；工期 57–97 人天 |
| 动态代理自动 façade | 运行时生成包装 | 免手写 | 仍需配置映射，无法免除响应归一化 |
| 双通道（首选） | 新增 raw 通道，façade 不动 | 新增 API 零手写、存量零回归 | 存在两套调用形态，需文档说明 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:163-167 -->
<!-- @comment: 模板要求给出备选方案及依据，据此以对比表列出四种候选方案 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:24-32 -->
<!-- @comment: 设计文档记录 V1.0、全量替换与双通道的取舍论证，据此填写备选方案优缺点 -->

### 2.2.3 方案决策

采用双通道方案。决策理由：

- 零手写的充分条件是接受生成 client 的 API 形态，raw 通道直接满足该条件。
- façade 保持存量可在两周内完成交付，且存量回归零风险。
- 数据面自研栈与生成 client 可共存，identity 模块已验证该模式。

后果：SDK 同时存在两种调用形态，资料中需明确 **raw 为主推、façade 为兼容**。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:169-173 -->
<!-- @comment: 模板要求给出方案决策与优缺点比对结论，据此陈述选择理由与后果 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:24-32 -->
<!-- @comment: 设计文档给出"采纳并交付"的结论与关键论证，据此形成决策理由 -->

## 2.3 详细方案设计

本特性拆分为三个子特性：

- SF-1：Python 控制面 raw 通道。
- SF-2：Java 控制面 raw 通道。
- SF-3：多仓依赖版本与模块注册。

### 2.3.1 功能原理

整体原理：`ControlPlaneClient` 一次性装配 region、endpoint、凭据、SSL 与超时，随后构建上游生成 client 并对外暴露。
用户直接以生成 Request 调用生成方法，签名、序列化、反序列化全部由上游 SDK 完成。

```mermaid
flowchart TB
  A["读取 region"] --> B["解析控制面 endpoint"]
  B --> C["加载凭据"]
  C --> D["构造 HttpConfig"]
  D --> E["ClientBuilder 构建 sync/async client"]
  E --> F["暴露 getSyncClient / sync_client"]
  F --> G["用户调用生成方法"]
  G --> H["上游签名与 HTTP 调用"]
  H --> I["生成 Response 返回用户"]
```

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:181-185 -->
<!-- @comment: 模板要求功能原理含流程图与关键路径说明，据此给出整体原理图 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:59-96 -->
<!-- @comment: 设计文档描述 raw 通道职责与生成 client 透传，据此绘制原理流程 -->

#### SF-1 Python 控制面 raw 通道

关键路径说明：

1. `ControlPlaneClient.__init__` 接收 `region`，为空时调用 `get_region()` 从环境变量解析。
2. `endpoint` 为空时调用 `get_control_plane_endpoint(region)`，优先读取 `AGENTARTS_CONTROL_ENDPOINT`。
   未设置环境变量时拼接 `https://agentarts.{region}.myhuaweicloud.com`。
3. 若同时注入 `sync_client` 与 `async_client`，直接赋值并返回，跳过构建。**场景**：单元测试时注入 mock client，或上层已自建 client 希望复用同一连接/凭据；**原因**：避免重复装配与重复建连，同时让测试可控。
4. 调用 `HttpConfig.get_default_config()` 获取默认配置，设置 `timeout` 与 `user_agent`（来自 `build_user_agent()`）。
5. `verify_ssl` 为字符串时写入 `ssl_ca_cert`；为布尔时写入 `ignore_ssl_verification = not verify_ssl`。
6. 通过 `Region(id=region, endpoint=endpoint)` 构造 SDK region 对象。
7. 调用 `create_credential()` 走 `CredentialProviderChain`（环境变量 → profile → metadata）。
8. 分别以 `AgentArtsClient.new_builder()` 与 `AgentArtsAsyncClient.new_builder()` 链式装配。
   装配 region、http_config、credentials 后调用 `build()`。
9. 结果保存到 `self.sync_client` 与 `self.async_client`，用户直接调用生成方法。

```mermaid
flowchart TD
  S["__init__"] --> R{"region 为空?"}
  R -->|是| R1["get_region()"]
  R -->|否| R2["使用入参 region"]
  R1 --> E{"endpoint 为空?"}
  R2 --> E
  E -->|是| E1["get_control_plane_endpoint(region)"]
  E -->|否| E2["使用入参 endpoint"]
  E1 --> I{"注入双 client?"}
  E2 --> I
  I -->|是| I1["直接赋值并返回"]
  I -->|否| H["HttpConfig.get_default_config()"]
  H --> H1["设置 timeout / user_agent / ssl"]
  H1 --> C["create_credential()"]
  C --> B1["构建 AgentArtsClient"]
  C --> B2["构建 AgentArtsAsyncClient"]
  B1 --> O["self.sync_client / self.async_client"]
  B2 --> O
```

<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:37-79 -->
<!-- @comment: Python 构造函数完整实现给出 region/endpoint/凭据/SSL/超时装配顺序，据此编写关键路径与流程图 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/utils/constant.py:82-105 -->
<!-- @comment: endpoint 解析函数说明环境变量覆盖与 region 拼接规则，据此描述第 2 步 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/utils/metadata.py:22-38 -->
<!-- @comment: create_credential 定义环境变量/profile/metadata 凭据链，据此描述第 7 步 -->

#### SF-2 Java 控制面 raw 通道

关键路径说明：

1. 四个构造重载统一委托到 `ControlPlaneClient(String, boolean, ICredentialProvider)`。
2. `region` 为空时调用 `Constants.getRegion()`，依次读取 `HUAWEICLOUD_SDK_REGION`、`HUAWEICLOUD_REGION`、`OS_REGION_NAME`。
   三者均未设置时回退默认 region。
3. 调用 `Constants.getControlPlaneEndpoint(region)`，优先读取 `AGENTARTS_CONTROL_ENDPOINT` 并确保 https。
   未设置环境变量时拼接 `https://agentarts.{region}.myhuaweicloud.com`。
4. 通过 `HttpConfig.getDefaultHttpConfig()` 获取默认配置并设置 `setIgnoreSSLVerification`。
5. 调用 `CredentialProviders.resolveBasic(credentialProvider)` 将 provider 解析为 `BasicCredentials`。
6. 使用 `new ClientBuilder<>(AgentArtsClient::new)` 链式装配 credential、httpConfig、endpoint 并 `build()`。
7. 以 `AgentArtsAsyncClient::new` 重复构建异步 client。
8. 公开 `getSyncClient()`、`getAsyncClient()`、`getRegion()`、`getEndpoint()`。

```mermaid
flowchart TD
  S["构造重载"] --> M["统一构造方法"]
  M --> R{"region 为空?"}
  R -->|是| R1["Constants.getRegion()"]
  R -->|否| R2["使用入参 region"]
  R1 --> E["Constants.getControlPlaneEndpoint(region)"]
  R2 --> E
  E --> H["HttpConfig.getDefaultHttpConfig()"]
  H --> H1["setIgnoreSSLVerification"]
  H1 --> C["CredentialProviders.resolveBasic"]
  C --> B1["ClientBuilder AgentArtsClient"]
  C --> B2["ClientBuilder AgentArtsAsyncClient"]
  B1 --> O["getSyncClient / getAsyncClient"]
  B2 --> O
```

<!-- @source: agentarts-sdk-java/agentarts-sdk-controlplane/src/main/java/com/huaweicloud/agentarts/sdk/controlplane/ControlPlaneClient.java:33-90 -->
<!-- @comment: Java 构造函数与 getter 实现给出重载委托、ClientBuilder 构建与暴露方式，据此编写关键路径与流程图 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-core/src/main/java/com/huaweicloud/agentarts/sdk/core/Constants.java:84-144 -->
<!-- @comment: Constants 定义 region 解析顺序与 endpoint 拼接规则，据此描述第 2、3 步 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-service/src/main/java/com/huaweicloud/agentarts/sdk/service/auth/CredentialProviders.java:27-41 -->
<!-- @comment: CredentialProviders 提供默认 provider 与 resolveBasic，据此描述第 5 步 -->

#### SF-3 多仓依赖版本与模块注册

关键路径说明：

1. Java root `pom.xml` 在 `<modules>` 中注册 `agentarts-sdk-controlplane`。
2. root `pom.xml` 将 `huaweicloud-sdk.version` 统一设置为 3.1.225。
   同时在 `dependencyManagement` 声明 `huaweicloud-sdk-agentarts` 与 `huaweicloud-sdk-core`。
3. `agentarts-sdk-controlplane/pom.xml` 依赖 `agentarts-sdk-service`、`huaweicloud-sdk-agentarts`、`huaweicloud-sdk-core`。
   版本由父 POM 统一管理。
4. `agentarts-sdk-bom/pom.xml` 在 `dependencyManagement` 中登记 `agentarts-sdk-controlplane`，供使用方统一引入。
5. Python `pyproject.toml` 新增 `huaweicloudsdkagentarts>=3.1.223` 与显式 `huaweicloudsdkcore>=3.1.223`。
   同时统一 `huaweicloudsdkagentidentity`、`huaweicloudsdkiam`、`huaweicloudsdkswr` 的版本下限。
6. `uv.lock` 按新依赖刷新，锁定实际安装版本 3.1.224。**作用范围**：`uv.lock` 仅约束本地开发、CI 与 `uv sync/install` 时的解析结果，保证可复现构建；正式运行时使用的是已安装的包版本，最终由 `pyproject.toml` 的版本约束（`>=3.1.223`）决定。发布到 PyPI 的 wheel 只携带依赖声明，不带 lock。
7. `service/__init__.py` 导出 `ControlPlaneClient`，并在 `__all__` 中登记。

```mermaid
flowchart LR
  ROOT["root pom.xml<br/>modules + version 3.1.225"] --> MOD["agentarts-sdk-controlplane/pom.xml"]
  ROOT --> BOM["agentarts-sdk-bom/pom.xml<br/>登记 controlplane"]
  MOD --> DEP["huaweicloud-sdk-agentarts<br/>huaweicloud-sdk-core"]
  PY["pyproject.toml<br/>>=3.1.223"] --> LOCK["uv.lock"]
  PY --> INIT["service/__init__.py 导出"]
  LOCK --> PKG["安装 3.1.224"]
```

<!-- @source: agentarts-sdk-java/pom.xml:44-47 -->
<!-- @comment: root pom 的 modules 列表包含 controlplane，据此描述第 1 步 -->
<!-- @source: agentarts-sdk-java/pom.xml:84 -->
<!-- @comment: root pom 定义 huaweicloud-sdk.version 为 3.1.225，据此描述第 2 步 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-controlplane/pom.xml:1-37 -->
<!-- @comment: controlplane 模块 POM 声明三项依赖，据此描述第 3 步 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-bom/pom.xml:55-56 -->
<!-- @comment: BOM 登记 agentarts-sdk-controlplane 坐标，据此描述第 4 步 -->
<!-- @source: agentarts-sdk-python/pyproject.toml:43-47 -->
<!-- @comment: pyproject 声明 huaweicloud 全族版本下限，据此描述第 5 步 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/__init__.py:7-22 -->
<!-- @comment: service 包导出 ControlPlaneClient，据此描述第 7 步 -->

### 2.3.2 接口设计

#### Java 公开接口

| 方法 | 签名 | 说明 |
| --- | --- | --- |
| 无参构造 | `ControlPlaneClient()` | region 自动解析，默认凭据 |
| region 构造 | `ControlPlaneClient(String region)` | 指定 region |
| SSL 构造 | `ControlPlaneClient(String region, boolean ignoreSslVerification)` | 指定 region 与 SSL 策略 |
| 完整构造 | `ControlPlaneClient(String region, boolean ignoreSslVerification, ICredentialProvider credentialProvider)` | 指定凭据 provider |
| 同步 client | `AgentArtsClient getSyncClient()` | 返回生成同步 client |
| 异步 client | `AgentArtsAsyncClient getAsyncClient()` | 返回生成异步 client |
| region | `String getRegion()` | 返回生效 region |
| endpoint | `String getEndpoint()` | 返回生效 endpoint |

Java 调用时序：

```mermaid
sequenceDiagram
  autonumber
  participant App as 应用
  participant CP as ControlPlaneClient
  participant CB as ClientBuilder
  participant AC as AgentArtsClient
  participant API as OpenAPI
  App->>CP: new ControlPlaneClient("cn-southwest-2")
  CP->>CP: Constants.getRegion / getControlPlaneEndpoint
  CP->>CP: CredentialProviders.resolveBasic
  CP->>CB: withCredential / withHttpConfig / withEndpoint
  CB->>AC: build()
  CP-->>App: 持有 syncClient/asyncClient
  App->>CP: getSyncClient()
  CP-->>App: AgentArtsClient
  App->>AC: listCoreRuntimes(request)
  AC->>API: GET /v1/core/runtimes（SDK-HMAC-SHA256）
  API-->>AC: 200 JSON
  AC-->>App: ListCoreRuntimesResponse
```

调用伪代码：

```java
ControlPlaneClient cp = new ControlPlaneClient("cn-southwest-2");
ListCoreRuntimesRequest req = new ListCoreRuntimesRequest().withLimit(10);
ListCoreRuntimesResponse resp = cp.getSyncClient().listCoreRuntimes(req);
int total = resp.getTotal();
```

> 以上 `listCoreRuntimes` 仅为示例，raw 通道其余管理面方法用法一致：构造对应生成 Request，直接调用生成 client 方法。

> **类命名说明**：阿里云 SDK 用 `AgentCore` / `AsyncAgentCore` 作为统一门面名（生成 client 名为 `Client`）。本 SDK 已存在数据面客户端（runtime/memory/gateway 等）与生成 `AgentArtsClient`，若直接叫 `AgentCore`/`AgentArtsClient` 会与生成 client 混淆。`ControlPlaneClient` 明确表达"控制面"职责，与数据面客户端区分清晰，故**保留现名**；如需与阿里风格对齐，可评估改为 `AgentArtsControlPlane`，但需同步修改代码、导出与文档。

<!-- @source: agentarts-sdk-java/agentarts-sdk-controlplane/src/main/java/com/huaweicloud/agentarts/sdk/controlplane/ControlPlaneClient.java:33-90 -->
<!-- @comment: Java 类公开四个构造重载与四个 getter，据此填写 Java 接口表与伪代码 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:187-199 -->
<!-- @comment: 模板要求接口设计含时序图、请求响应示例与伪代码，据此组织本节结构 -->
<!-- @source: huaweicloud-sdk-java-v3/services/agentarts/src/main/java/com/huaweicloud/sdk/agentarts/v1/AgentArtsMeta.java:1934-1950 -->
<!-- @comment: 生成包定义 ListCoreRuntimes 的 GET 路径与查询字段，据此编写请求响应示例 -->
<!-- @source: huaweicloud-sdk-java-v3/services/agentarts/src/main/java/com/huaweicloud/sdk/agentarts/v1/model/ListCoreRuntimesRequest.java:13-103 -->
<!-- @comment: 上游 Request 定义 runtime_ids 为逗号分隔 String、offset 从 1 起、limit 10-100，据此修正请求示例 -->
<!-- @source: huaweicloud-sdk-java-v3/services/agentarts/src/main/java/com/huaweicloud/sdk/agentarts/v1/model/CoreRunAgentRuntimeBasic.java:1-40 -->
<!-- @comment: 上游模型定义 id/name/description/latest_version/created_at/updated_at 等真实字段，据此修正响应示例 -->

#### Python 公开接口

| 方法/属性 | 签名 | 说明 |
| --- | --- | --- |
| 构造 | `ControlPlaneClient(region=None, *, verify_ssl=True, timeout=30.0, endpoint=None, sync_client=None, async_client=None)` | 支持注入已建 client |
| 同步 client | `sync_client: AgentArtsClient` | 生成同步 client |
| 异步 client | `async_client: AgentArtsAsyncClient` | 生成异步 client |
| region 属性 | `region: str` | 生效 region |
| endpoint 属性 | `endpoint: str` | 生效 endpoint |

Python 调用时序：

```mermaid
sequenceDiagram
  autonumber
  participant App as 应用
  participant CP as ControlPlaneClient
  participant HC as HttpConfig
  participant AC as AgentArtsClient
  participant API as OpenAPI
  App->>CP: ControlPlaneClient("cn-southwest-2")
  CP->>CP: get_region / get_control_plane_endpoint
  CP->>HC: get_default_config + timeout + ssl
  CP->>CP: create_credential()
  CP->>AC: new_builder().build()
  CP-->>App: sync_client / async_client
  App->>AC: list_core_runtimes(request)
  AC->>API: GET /v1/core/runtimes（SDK-HMAC-SHA256）
  API-->>AC: 200 JSON
  AC-->>App: ListCoreRuntimesResponse
```

调用伪代码：

```python
from huaweicloudsdkagentarts.v1 import ListCoreRuntimesRequest
from agentarts.sdk.service import ControlPlaneClient

cp = ControlPlaneClient("cn-southwest-2", timeout=30.0)
resp = cp.sync_client.list_core_runtimes(ListCoreRuntimesRequest(limit=10))
total = resp.total
```

<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:37-79 -->
<!-- @comment: Python 构造函数签名与 sync_client/async_client 属性，据此填写 Python 接口表与伪代码 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:116-127 -->
<!-- @comment: 设计文档列出 Python 接口、配置映射与导出位置，据此补充接口说明 -->
<!-- @source: huaweicloud-sdk-python-v3/huaweicloud-sdk-agentarts/huaweicloudsdkagentarts/v1/agentarts_client.py:2943-2962 -->
<!-- @comment: 生成包 list_core_runtimes 方法签名与调用方式，据此编写 Python 伪代码 -->
<!-- @source: huaweicloud-sdk-python-v3/huaweicloud-sdk-agentarts/huaweicloudsdkagentarts/v1/model/list_core_runtimes_request.py:1-80 -->
<!-- @comment: Python 上游 Request 同样以 runtime_ids 逗号分隔 String 与 offset/limit 约束定义，据此修正 Python 请求示例 -->
<!-- @source: huaweicloud-sdk-java-v3/services/agentarts/src/main/java/com/huaweicloud/sdk/agentarts/v1/model/CoreRunAgentRuntimeBasic.java:1-40 -->
<!-- @comment: 响应条目字段以 Java 上游模型为准（Python 生成模型同源），据此修正 Python 响应示例 -->

#### 异常与错误语义

| 场景 | Java | Python |
| --- | --- | --- |
| 凭据缺失 | `BasicCredentials` 解析失败抛 SDK 异常 | `create_credential()` 抛凭据链异常 |
| HTTP 非 2xx | 生成 client 抛 `ServiceResponseException` | 生成 client 抛 `ClientRequestException` / `ServerResponseException` |
| 反序列化失败 | `JsonUtils` 转换异常 | `json` 解析异常 |
| SSL 校验失败 | `SSLHandshakeException` | `ssl.SSLError` |

raw 通道不吞异常、不转换异常，保持上游语义。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:187-199 -->
<!-- @comment: 模板要求接口设计覆盖异常与兼容性，据此补充错误语义表 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:207-216 -->
<!-- @comment: 设计文档声明 raw 通道直出上游类型，据此明确异常不转换 -->

### 2.3.3 界面设计

本特性为 SDK 能力，不涉及 Console 或图形界面，无 UCD 设计输入。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:201-205 -->
<!-- @comment: 模板将界面设计列为可选项，据此说明本特性不涉及界面 -->

### 2.3.4 数据结构设计

本特性不新增数据库表、不新增缓存、不新增消息主题。数据结构体现为配置对象与依赖声明。

控制面客户端配置对象：

| 字段 | 类型（Java/Python） | 默认值 | 说明 |
| --- | --- | --- | --- |
| region | String / str | 环境变量解析 | 华为云 region |
| endpoint | String / str | region 推导 | 控制面 endpoint |
| ignoreSslVerification | boolean / bool | false / True 取反 | 是否跳过证书校验 |
| sslCaCert | String / str | 无 | CA 证书路径 |
| timeout | int（HttpConfig）/ float | 默认 / 30.0 | 请求超时 |
| userAgent | String / str | 默认 / build_user_agent() | 用户代理 |
| credentialProvider | ICredentialProvider / Credentials | 默认 provider / 凭据链 | 凭据来源 |

环境变量：

| 变量 | 作用 | 生效端 |
| --- | --- | --- |
| `AGENTARTS_CONTROL_ENDPOINT` | 覆盖控制面 endpoint | Java/Python |
| `HUAWEICLOUD_SDK_REGION` / `HUAWEICLOUD_REGION` / `OS_REGION_NAME` | region 解析 | Java |
| `HUAWEICLOUD_SDK_AK` / `HUAWEICLOUD_SDK_SK` | AK/SK 凭据 | Java/Python |
| `HUAWEICLOUD_SDK_SECURITY_TOKEN` | 临时凭据 token | Java/Python |

Java 依赖声明（root POM 片段）：

```xml
<properties>
  <huaweicloud-sdk.version>3.1.225</huaweicloud-sdk.version>
</properties>
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>com.huaweicloud.sdk</groupId>
      <artifactId>huaweicloud-sdk-agentarts</artifactId>
      <version>${huaweicloud-sdk.version}</version>
    </dependency>
  </dependencies>
</dependencyManagement>
```

Python 依赖声明（pyproject 片段）：

```toml
dependencies = [
  "huaweicloudsdkcore>=3.1.223",
  "huaweicloudsdkagentarts>=3.1.223",
  "huaweicloudsdkagentidentity>=3.1.223",
  "huaweicloudsdkiam>=3.1.223",
  "huaweicloudsdkswr>=3.1.223",
]
```

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:207-217 -->
<!-- @comment: 模板要求给出数据结构设计或说明不涉及，据此以配置对象与环境变量表呈现 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:37-64 -->
<!-- @comment: Python 构造函数字段与默认值，据此填写配置对象表 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-core/src/main/java/com/huaweicloud/agentarts/sdk/core/Constants.java:84-144 -->
<!-- @comment: Constants 定义 region 与 endpoint 环境变量，据此填写环境变量表 -->
<!-- @source: agentarts-sdk-python/pyproject.toml:43-47 -->
<!-- @comment: pyproject 依赖声明片段，据此编写 TOML 示例 -->
<!-- @source: agentarts-sdk-java/pom.xml:84 -->
<!-- @comment: root pom 版本属性，据此编写 XML 示例 -->

### 2.3.5 配置项和特性开关设计

本特性不新增服务端配置项，不新增特性开关。raw 通道为纯新增能力，存量调用方不受影响；使用方通过构造参数与环境变量控制行为。

兼容性设计：

- 新增构造参数均为可选，不改变既有调用。
- `AGENTARTS_CONTROL_ENDPOINT` 为可选覆盖，未设置时按 region 推导。
- 依赖版本升级通过存量回归验证，避免老版本升级后行为变化。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:219-223 -->
<!-- @comment: 模板要求说明配置项与特性开关及兼容性，据此说明不新增开关并给出兼容设计 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:34-40 -->
<!-- @comment: 设计文档"明确不做"与新增定位，据此支撑无开关结论 -->

### 2.3.6 计费设计

本特性为客户端 SDK 能力，不产生服务端资源消耗，不新增计费项。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:225-229 -->
<!-- @comment: 模板将计费设计列为可选项，据此说明不涉及计费 -->

### 2.3.7 AI相关的设计（可选）

本特性不涉及模型调用、Prompt、训练数据、RAG 或记忆机制，无 AI 相关设计。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:231-249 -->
<!-- @comment: 模板要求涉及 AI 时开展设计，据此说明本特性不涉及 AI 能力 -->

# 3 可靠可用

| 分类 | 设计检查项 | 是否涉及 | 实现方案 |
| --- | --- | --- | --- |
| 过载控制 | 资源控制（CPU/内存/IO） | 否 | SDK 无服务端资源 |
| | 流量过载或批量数据过载 | 否 | 客户端调用，无服务端流量入口 |
| | 消息中间件过载 | 否 | 不使用 Redis/Kafka |
| | 海量数据存储/查询过载 | 否 | 无数据存储 |
| | API 调用过载 | 是 | **控制面**由上游生成 client 的 `HttpConfig.timeout` 控制；**数据面**由自研 `BaseHTTPClient` / `http_client.py` 自身的超时与重试控制，二者独立；调用方按需限流 |
| 数据可靠性 | 数据冗余 | 否 | 无数据持久化 |
| | 数据/事务一致性 | 否 | 无事务 |
| | 数通传输可靠性 | 是 | 依赖上游 SDK 的 HTTP 重试与连接复用 |
| | 误删除或恶意删除找回 | 否 | 无数据 |
| 系统可靠性 | 全局影响系统命令 | 否 | 不执行系统命令 |
| | 系统底层/内核技术引用 | 否 | 无 |
| | 自动化处置功能 | 否 | 无 |
| 故障管理 | 故障监控 | 否 | SDK 无监控上报 |
| | 故障隔离 | 是 | 控制面异常不影响数据面调用链 |
| | 故障恢复 | 是 | 无状态，进程重启即恢复 |
| 无单点架构 | 节点冗余 | 否 | 客户端库无节点 |
| | 容灾 1.2 | 否 | 无状态 |
| | 跨 AZ | 否 | 无部署形态 |
| | 跨 Region | 否 | 单 region 调用 |

可靠性要点：控制面 raw 通道与数据面自研栈相互隔离，控制面异常不阻断数据面；客户端无状态，故障恢复依赖进程重启；超时、重试、连接池由上游 `huaweicloud-sdk-core` 统一承载。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:251-283 -->
<!-- @comment: 模板给出可靠可用检查项表，据此逐项判定并填写实现方案 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/architecture-context-packet.yaml:68-95 -->
<!-- @comment: 上下文包声明控制面与数据面调用链隔离，据此填写故障隔离与恢复结论 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:55-62 -->
<!-- @comment: Python 设置 HttpConfig timeout，据此填写 API 调用过载控制方案 -->

## 3.1 可靠性设计点（阶段一已实现）

本特性为无状态客户端 SDK，可靠性设计点如下（均为阶段一已实现能力，需求来源为云可靠性基线 DFR，本次无需新增可靠性开发项）：

| 设计点 | 已实现方式 | 基线追溯 |
|--------|-----------|----------|
| 超时与重试 | 控制面由生成 client 的 `HttpConfig.timeout`（Python 默认 30s）与上游重试/连接复用承载；数据面由自研栈自身超时控制 | DFR-ISL-003.0-01 |
| 控制面与数据面故障隔离 | 两条链路独立 client、独立代码路径，数据面零改动，控制面异常不影响数据面 | DFR-ISL-001.0-01 |
| 快速失败 | region/endpoint/凭据/SSL 在构造期解析，失败即抛上游原生异常，不返回半初始化对象 | DFR-ISL-003.0-11 |
| 异步防扩散 | 提供异步 client（Java `AgentArtsAsyncClient` / Python `async_client`），避免同步阻塞 | DFR-ISL-003.0-02 |
| 依赖版本一致性 | root POM 统一版本、BOM 登记模块、Python `pyproject` 约束 + `uv.lock` 锁定 | DFR-DPC-001.0-01 |
| 无状态故障恢复 | SDK 不持久化、不用中间件、无部署形态，进程重启即恢复 | DFR-MNT-020.0-02 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/fmea-cloud-analysis.md:3-20 -->
<!-- @comment: FMEA 识别超时、隔离、快速失败、版本一致性等故障模式，据此归纳可靠性设计点 -->
<!-- @source: C:\Users\z00797547\.cac\skills\sdd-design-reliability\references\云可靠性基线.md:276-310 -->
<!-- @comment: 云可靠性基线给出 DFR-ISL 系列要求与等级，据此填写基线追溯列 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:55-62 -->
<!-- @comment: Python 构造期设置 HttpConfig timeout，据此说明超时已实现 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:24-41 -->
<!-- @comment: 方案边界说明数据面零改动与双通道隔离，据此说明隔离设计点 -->

# 4 安全/隐私设计

## 安全引导问卷

### 问卷1：该特性安全复杂度高/低

| 问题（复杂度判定标准） | 分析结论 | 分析说明 |
| --- | --- | --- |
| 单点问题优化/安全资产数增加或变更很少→低；局点定制/独立功能/组网变更较大/代码变动大/功能几乎重做/安全资产种类增加或变更较多→高 | 低 | 纯新增 SDK raw 通道，无组网、暴露面与凭据类型变化；安全资产仅涉及既有 AK/SK、既有 TLS 证书与新增上游依赖包 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:17-30 -->
<!-- @comment: 影响分析表明变更为新增模块与依赖升版，无组网与凭据类型变化，据此判定安全复杂度为低 -->

### 问卷2：防护分类判定

| 防护分类 | 问题 | 分析结论 | 分析说明 | 目的 |
| --- | --- | --- | --- | --- |
| 网络安全 | 是否涉及对外暴露的网络通信矩阵变化？ | 否 | 复用既有管理面域名与 443 端口，无新增端口、协议或网元 | 暴露面 |
| 身份安全 | 是否新增安全凭据？ | 否 | 沿用租户 AK/SK 与临时安全令牌，不新增凭据类型 | 暴露面 |
| 身份安全 | 是否某个安全凭据用于新用途或赋予新权限？ | 否 | 凭据仍用于管理面 OpenAPI 签名调用，用途与权限不变 | 暴露面 |
| 身份安全 | 是否权限变化？ | 否 | 沿用租户既有 IAM 权限 | 暴露面 |
| 负载安全 | 是否新增一个进程？ | 否 | 库内组件，无新增进程 | 暴露面 |
| 应用安全 | 是否新增/变更对外暴露的API接口？ | 否 | 不新增对外 REST API，仅新增 SDK 调用入口 | 暴露面 |
| 应用安全 | 是否新增/变更内部服务间接口且涉及认证/鉴权方式变化？ | 否 | 不新增内部服务接口，签名方式沿用 SDK-HMAC-SHA256 | 暴露面 |
| 应用安全 | 是否涉及默认安全配置的变化？ | 是（与存量一致） | raw 通道沿用存量默认：TLS 校验默认开启、endpoint 强制 https，未改变默认安全配置 | 价值资产 |
| 应用安全 | 是否引入新的第三方组件、SDK或库？ | 否 | `huaweicloud-sdk-agentarts` 与 `huaweicloud-sdk-core` 均为华为云二方 SDK，不属于第三方组件 | 供应链安全 |
| 数据安全 | 是否新的加解密场景、或加解密场景发生变化？ | 否 | 沿用 SDK-HMAC-SHA256 签名与 TLS，不新增加解密算法 | 价值资产 |
| 数据安全 | 是否涉及敏感数据的存储、传输、打印、上传下载、使用？ | 是 | AK/SK 与临时令牌参与签名，需保证不打印、不落盘 | 价值资产 |
| 数据安全 | 是否使用新的OBS桶？或是否OBS桶内存放一种新的数据？ | 否 | 不使用 OBS | 价值资产 |
| 其它 | 是否可能存在其他安全合规情况 | 否 | 无公网地址硬编码、无数据跨境 | 识别其它 |

<!-- @source: skill:sdd-multi-feature-security-design -->
<!-- @comment: 该技能 security-checklist 问卷定义防护分类与判定规则，据此逐项填写结论 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:43-57 -->
<!-- @comment: 影响分析指出控制面新增签名链路与凭据风险，据此将敏感数据处理判定为是 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:55-59 -->
<!-- @comment: 需求摘要列出新增上游生成包与显式 core 依赖，据此将第三方组件项判定为是 -->

## 场景安全分析

### 口令

| 编号 | 资产名称 | 数据类型 | 数据内容 | 变更组件 | 生命周期阶段 | 来源 | 接口变化 | 数据流变化 | 攻击向量 | 攻击影响 | 设计缓解措施 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| B-01 | 租户 AK/SK | 口令 | AccessKey/SecretKey，用于 SDK-HMAC-SHA256 请求签名 | agentarts-sdk-controlplane、control_plane_client.py | 存储、传输、使用 | feature-impact-analysis.md §4 数据流向影响 | 新增 `ControlPlaneClient` 调用入口，签名链路新增 | 控制面新增签名链路，凭据由环境变量/profile 注入 | 凭据泄露、暴力破解、日志明文打印、硬编码 | 未授权访问管理面、数据窃取 | 凭据由环境变量/profile 注入，不写入代码与配置，不打印、不落盘 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:43-45 -->
<!-- @comment: 影响分析说明控制面走 SDK-HMAC-SHA256 签名且凭据由 provider/凭据链注入，据此填写资产数据内容与数据流变化 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/utils/metadata.py:22-38 -->
<!-- @comment: create_credential 定义环境变量/profile/metadata 凭据链，据此描述凭据注入路径 -->
<!-- @source: skill:sdd-multi-feature-security-design -->
<!-- @comment: 该技能 scene-analysis-guidance 定义14列场景分析模板与攻击向量参考，据此组织表格 -->

### 会话/Token

| 编号 | 资产名称 | 数据类型 | 数据内容 | 变更组件 | 生命周期阶段 | 来源 | 接口变化 | 数据流变化 | 攻击向量 | 攻击影响 | 设计缓解措施 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| B-02 | 临时安全令牌 | token | `HUAWEICLOUD_SDK_SECURITY_TOKEN` 临时凭据 | agentarts-sdk-controlplane、control_plane_client.py | 存储、传输、使用 | feature-impact-analysis.md §4 数据流向影响 | 新增 `ControlPlaneClient` 调用入口 | 临时令牌随凭据链读取并参与签名 | token 窃取、token 重放 | 未授权访问管理面 | 由环境变量注入，不打印、不落盘，随凭据对象生命周期使用 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:43-45 -->
<!-- @comment: 影响分析说明凭据链支持临时凭据，据此识别临时安全令牌资产与攻击向量 -->
<!-- @source: skill:sdd-multi-feature-security-design -->
<!-- @comment: 该技能攻击向量参考给出 token 窃取/重放向量，据此填写攻击向量与影响 -->

### 数字证书

| 编号 | 资产名称 | 数据类型 | 数据内容 | 变更组件 | 生命周期阶段 | 来源 | 接口变化 | 数据流变化 | 攻击向量 | 攻击影响 | 设计缓解措施 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| C-01 | 管理面 TLS 服务器证书 | 数字证书 | AgentArts 管理面 HTTPS 服务端证书，SDK 作为客户端校验对端 | agentarts-sdk-controlplane、control_plane_client.py | 使用（校验） | feature-impact-analysis.md §4 数据流向影响 | 新增控制面 HTTPS 调用链路 | 控制面请求经 TLS 传输并校验对端证书 | 证书伪造、中间人攻击、过期证书使用 | 通信窃听、身份冒充 | `verify_ssl` 默认 True、`ignoreSslVerification` 默认 false，校验对端证书；支持自定义 CA |

<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:58-64 -->
<!-- @comment: Python 默认 verify_ssl=True 并据此设置 SSL 配置，据此填写证书校验缓解措施 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-controlplane/src/main/java/com/huaweicloud/agentarts/sdk/controlplane/ControlPlaneClient.java:41-56 -->
<!-- @comment: Java 构造参数 ignoreSslVerification 默认 false，据此填写证书校验缓解措施 -->
<!-- @source: skill:sdd-multi-feature-security-design -->
<!-- @comment: 该技能攻击向量参考给出证书伪造/中间人向量，据此填写攻击向量与部分缓解判定 -->


### 其他数据

| 编号 | 资产名称 | 数据类型 | 数据内容 | 变更组件 | 生命周期阶段 | 来源 | 接口变化 | 数据流变化 | 攻击向量 | 攻击影响 | 设计缓解措施 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| E-01 | 控制面 endpoint 配置 | 其他数据 | `AGENTARTS_CONTROL_ENDPOINT` 或由 region 推导的控制面 endpoint | agentarts-sdk-controlplane、control_plane_client.py | 生成、传输、使用 | feature-impact-analysis.md §4 数据流向影响 | 新增 endpoint 解析入口 | endpoint 由环境变量或 region 推导，强制 https | endpoint 篡改导致流量劫持 | 中间人攻击、请求重定向 | endpoint 强制 https，默认由 region 推导，环境变量覆盖仅接受 https |

<!-- @source: agentarts-sdk-java/agentarts-sdk-core/src/main/java/com/huaweicloud/agentarts/sdk/core/Constants.java:84-144 -->
<!-- @comment: Constants 定义 endpoint 解析与环境变量覆盖并确保 https，据此填写其他数据资产与缓解措施 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:43-45 -->
<!-- @comment: 影响分析说明 endpoint 支持环境变量覆盖，据此识别 endpoint 配置资产 -->

## API安全设计

本特性不新增对外 REST API，仅新增 SDK 调用入口；被调用的 AgentArts 管理面 OpenAPI 沿用既有认证鉴权与细粒度权限，SDK 侧不改变权限模型。以下为 SDK 侧对既有管理面接口的安全设计要点。

## DB安全设计

本特性不涉及数据库，无 DB 安全设计。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:55-59 -->
<!-- @comment: 需求摘要明确无 DB，据此说明不涉及数据库安全设计 -->

## OBS桶安全设计

本特性不使用 OBS 桶，无 OBS 安全设计。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:55-59 -->
<!-- @comment: 需求摘要明确无 OBS，据此说明不涉及 OBS 安全设计 -->

## 4.2.5 安全资产库

> 分析结论：本特性为二方 SDK 复用改造，安全资产以"使用型"为主——使用租户 IAM AK/SK 调用管理面、使用管理面 TLS 服务器证书校验对端；不新增账号、密钥；上游生成包为二方 SDK，不作为第三方软件包安全资产。

### 4.2.5.1 账号和凭据

#### 账号和凭据（IAM）

| 微服务 | 账号名称 | 账号类别 | 账号描述 | 凭据名称 | 凭据类别 | 凭据描述 | 账号使用场景 | 账号用途 | 账号登录场景 | 账号权限级别 | 账号权限访问范围 | 凭据使用场景 | 凭据用途 | 凭据登录场景 | 凭据权限级别 | 凭据权限访问范围 | 凭据有效周期 | 凭据更新方式 | 凭据自动化纳管 | 存储介质 | 凭据本地加密算法 | 凭据加密机制 | 凭据是否打印匿名化 | 凭据生命周期 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| AgentArts SDK | 租户 IAM 用户 | IAM用户 | 使用调用方提供的 AK/SK 访问 AgentArts 管理面 OpenAPI | AK/SK | 认证签名sk | AccessKey/SecretKey，用于 SDK-HMAC-SHA256 请求签名 | 机机 | 租户或用户业务使用 | 远程 | 最小化授权 | 本服务业务资源/本服务业务数据 | 机机 | 租户或用户业务使用 | 远程 | 最小化授权 | 本服务业务资源/本服务业务数据 | 长期/临时 | 手动更新 | 不纳管 | 环境变量/配置文件/内存 | 不加密 | 其它（依赖调用方环境管理） | 不打印 | 长期（AK/SK）/临时（临时安全令牌） |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:43-45 -->
<!-- @comment: 影响分析说明 Java 走 CredentialProviders、Python 走 create_credential 凭据链，据此填写 IAM 账号与凭据属性 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/utils/metadata.py:22-38 -->
<!-- @comment: create_credential 定义环境变量/profile/metadata 凭据链，据此填写存储介质与纳管方式 -->
<!-- @source: skill:sdd-multi-feature-security-design -->
<!-- @comment: 该技能 IAM 模板定义账号与凭据字段，据此按模板格式组织表格 -->

#### 账号和凭据（系统）

不涉及。分析过程：本特性为库内 SDK，不创建 OS/数据库/中间件账号，不持有系统级凭据；所有认证均复用调用方提供的租户 AK/SK，因此无系统账号与系统凭据。

#### 账号和凭据（应用）

不涉及。分析过程：本特性不注册 APP/COA/W3 应用账号，也不生成应用级 AccessKey；SDK 仅消费调用方注入的凭据，因此无应用账号与凭据。

### 4.2.5.2 密钥

不涉及。分析过程：签名密钥由 AK/SK 经 HMAC-SHA256 派生，属算法过程而非独立密钥资产；SDK 不生成、不存储、不轮转独立密钥，故无新增密钥资产。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:55-59 -->
<!-- @comment: 需求摘要明确不新增凭据类型、复用 SDK-HMAC-SHA256，据此说明无新增密钥资产 -->

### 4.2.5.3 证书

| 微服务 | 证书名称 | 证书描述 | 证书类别 | 证书使用场景 | 证书来源 | 获取方式 | 密钥对强度 | 证书有效期 | 是否一机一证 | 私钥及证书自动化纳管 | 私钥存储介质 | 私钥本地加密算法 | 私钥加密机制 | 证书存储介质 | 证书更新方式 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| AgentArts SDK | AgentArts 管理面 TLS 服务器证书 | 管理面 OpenAPI 的 HTTPS 服务端证书，SDK 作为客户端校验对端身份 | 服务器证书 | 管理面 | 华为云证书 | 自动生成和部署（服务端部署，SDK 不持有私钥） | 算法足够安全/有效长度足够安全（由服务端保证） | 由服务端证书决定，SDK 校验有效期 | 不涉及（SDK 不持有证书） | 未纳管（SDK 不持有私钥） | 不涉及 | 不涉及 | 不涉及 | 系统信任库/自定义 CA 文件（ssl_ca_cert）/内存 | 跟随版本更新（随运行环境信任库） |

<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:58-64 -->
<!-- @comment: Python 侧 verify_ssl 为字符串时写入 ssl_ca_cert，据此填写证书存储介质与自定义 CA 能力 -->
<!-- @source: agentarts-sdk-java/agentarts-sdk-controlplane/src/main/java/com/huaweicloud/agentarts/sdk/controlplane/ControlPlaneClient.java:41-56 -->
<!-- @comment: Java 侧 ignoreSslVerification 默认 false 交由 HttpConfig 校验，据此填写证书校验属性 -->
<!-- @source: skill:sdd-multi-feature-security-design -->
<!-- @comment: 该技能 cert 模板定义证书资产字段，据此按模板格式组织表格 -->

## 安全设计总结

控制面 raw 通道复用华为云 SDK 的签名与 TLS 机制，不新增凭据类型与网络暴露面。核心安全要求为：AK/SK 与临时令牌由环境变量/profile 注入，不打印、不落盘；TLS 校验默认开启且 endpoint 强制 https；新增上游依赖通过官方仓库获取并锁定版本与哈希。本特性共关联 16 条安全规范，其中 3 条需在设计中强化（凭据内存生命周期、证书吊销状态校验、依赖完整性校验）。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:48-57 -->
<!-- @comment: 影响分析指出凭据/密钥泄露风险与缓解方向，据此汇总安全设计结论 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:55-59 -->
<!-- @comment: 需求摘要明确不新增凭据类型与对外 API，据此支撑无新增暴露面结论 -->

## 隐私设计

本特性不采集、不存储、不上传个人数据，不涉及隐私场景变化。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/requirement-digest.md:55-59 -->
<!-- @comment: 需求摘要表明本特性仅复用 SDK 调用能力，无个人数据处理，据此说明不涉及隐私设计 -->

# 5 性能成本设计

本特性为客户端 SDK 能力，不新增服务端接口，无服务端性能规格要求。

性能要点：

- 生成 client 复用底层连接池，避免重复建连。
- `HttpConfig.timeout` 可配置，防止长时间阻塞。
- 控制面调用与数据面调用相互独立，不共享请求链路。
- 依赖升级不改变存量调用路径，存量性能特征不变。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:466-470 -->
<!-- @comment: 模板要求说明性能成本设计，据此给出客户端性能要点 -->
<!-- @source: agentarts-sdk-python/src/agentarts/sdk/service/control_plane_client.py:55-62 -->
<!-- @comment: HttpConfig 设置 timeout 与 user_agent，据此说明超时与连接复用 -->

# 6 可服务性设计

日志与定位：

- SDK 不主动打印凭据；调用失败时抛出上游异常，包含 HTTP 状态码与请求 ID。
- 用户可通过 `getEndpoint()` / `endpoint` 确认生效 endpoint，辅助定位 region 配置问题。

升级与回退：

- Java 通过 BOM 统一版本，升级仅需调整 `huaweicloud-sdk.version`。
- Python 通过 `pyproject.toml` 版本约束升级，`uv.lock` 锁定实际版本。
- 回退时降低依赖版本即可，raw 通道为新增能力，不影响存量方法。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:472-486 -->
<!-- @comment: 模板要求说明日志、监控、升级与回退方案，据此给出可服务性设计 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:141-160 -->
<!-- @comment: 设计文档给出依赖版本管理与锁文件说明，据此编写升级回退方案 -->

# 7 资料设计

> 说明：本特性为 SDK 控制面 raw 通道新增能力，涉及**租户侧**资料刷新；**管理员侧**资料不涉及。涉及刷新的资料各对应一个资料 Story（ST-006~ST-012），详见第 8 章。

## 7.1 租户侧资料

当前需求是否涉及租户侧资料刷新：**Y**。

| 资料名称 | 涉及资料刷新的情况说明 | 是否刷新资料（Y/N） | 改动点或不涉及原因 |
| --- | --- | --- | --- |
| 产品介绍 | 介绍产品是什么、价值、应用场景、约束限制 | N | 不改变产品定位 |
| 快速入门 | 基于典型场景、流程的入门介绍 | Y | 增加 Java/Python/Node.js raw 通道调用示例 |
| 用户指南 | 基于 Console 的使用和管理指导 | Y | 增加双通道选择与配置说明（region/endpoint/SSL/timeout） |
| API参考 | API 概述、约束与限制、接口描述、示例代码 | Y | 增加 raw 通道透传的管理面方法清单与示例 |
| 最佳实践 | 多服务组合的实践指导 | N | 无新增实践场景 |
| 计费说明 | 计费模式、计费项、计费样例 | N | 不涉及计费 |
| 常见问题 | 常见问题与答复 | Y | 增加 raw 与 façade 差异、迁移建议 |
| 故障排除 | 租户可处理的故障处理思路与案例 | Y | 增加凭据、endpoint、TLS 排查 |
| SDK参考 | SDK 调用方法与使用说明 | Y | 增加 `ControlPlaneClient`（Java/Python/Node.js）用法 |
| 界面信息 | Console 界面帮助面板/抽屉帮助 | N | 无界面 |
| 开发指南 | 客户应用开发规范与最佳实践 | Y | 增加"新增管理面 API 仅升版本"的接入说明 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:488-549 -->
<!-- @comment: 模板给出租户侧资料清单与四列结构，据此按模板格式逐项判定是否刷新 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:1-16 -->
<!-- @comment: FE.md 特性概述说明新增 raw 通道能力，据此确定快速入门/用户指南/API参考/SDK参考需刷新 -->
<!-- @source: INFERENCE -->
<!-- @comment: 依据用户资料评审反馈补充 Node.js 仓（仓库待提供）到示例范围 -->

## 7.2 管理员侧资料

当前需求是否涉及管理员侧资料刷新：**N**。本特性为 SDK 库内能力，无后台安装、运维、监控、告警等管理员操作变更。

| 使用场景 | 资料名称 | 是否刷新资料（Y/N） | 不涉及原因 |
| --- | --- | --- | --- |
| 软件安装 | 安装指南 | N | 无安装部署变更 |
| 日常维护 | 巡检指南、备份与恢复、安全管理、监控指南、高危操作、容灾管理、系统上下电、日志参考、错误码参考、命令参考 | N | 无后台运维操作变更 |
| 故障处理 | 故障处理、告警处理、应急预案 | N | 无服务端故障处理变更 |
| 扩容升级 | 扩容指南、升级指南 | N | SDK 随依赖版本升级，无独立升级流程 |
| 安全参考 | 通信矩阵、账号一览表、证书一览表、安全加固一览表 | N | 无新增端口、账号、证书 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:488-549 -->
<!-- @comment: 模板给出管理员侧资料清单，据此逐项判定不涉及 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:167-181 -->
<!-- @comment: 架构影响分析表明无新增进程、端口与部署形态，据此支撑管理员侧资料不涉及 -->

## 7.3 其他资料

无其他资料。

<!-- @source: INFERENCE -->
<!-- @comment: 本特性为库内 SDK，无自定义资料，据此说明无其他资料 -->

# 8 Story/Task任务列表

任务列表基于功能点分解，按微服务/组件粒度横向拆分：4 个功能子特性（SF-1 Python 控制面 raw 通道、SF-2 Java 控制面 raw 通道、SF-3 多仓依赖版本与模块注册、SF-4 Node.js 控制面 raw 通道）拆分为 6 个功能 US（US-A1~US-A6，含 1 个验证 US），并按 7 本待修改租户文档拆分为 7 个资料 US（US-D1~US-D7），共 13 个 US（ST-001~ST-013）。工作量评估见附录「需求分解」章节。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:391-534 -->
<!-- @comment: FE.md 功能原理章节描述 SF-1/SF-2/SF-3 三个子特性，据此确定功能 US 拆分来源 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/FE.md:1374-1390 -->
<!-- @comment: FE.md 7.4 列出 7 本待修改租户文档，据此确定资料 US 数量为 7 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/story-list.md:9-12 -->
<!-- @comment: story-list 记录 5 功能 + 7 资料共 12 Story 的拆分策略，据此写入任务列表概述 -->

| 编号 | 类型 | 标题 | 所属仓库 | 依赖 |
| --- | --- | --- | --- | --- |
| ST-001 (US-A1) | Story | Python 控制面 raw 通道 `ControlPlaneClient` 与导出 | agentarts-sdk-python | 无 |
| ST-002 (US-A2) | Story | Python 依赖升版与 lock 刷新 | agentarts-sdk-python | ST-001 |
| ST-003 (US-A3) | Story | Java `agentarts-sdk-controlplane` 模块与 `ControlPlaneClient` | agentarts-sdk-java | 无 |
| ST-004 (US-A4) | Story | Java root POM 与 BOM 注册及版本升级 | agentarts-sdk-java | ST-003 |
| ST-005 (US-A5) | Story | 双仓存量回归与只读联调验证 | 双仓 | ST-001~ST-004 |
| ST-013 (US-A6) | Story | Node.js 控制面 raw 通道 `ControlPlaneClient`（仓库待提供） | Node.js SDK 仓（待提供） | 无 |
| ST-006 (US-D1) | Story | 快速入门更新 | 资料 | ST-001、ST-003 |
| ST-007 (US-D2) | Story | 用户指南更新 | 资料 | ST-001、ST-003 |
| ST-008 (US-D3) | Story | API参考更新 | 资料 | ST-001、ST-003 |
| ST-009 (US-D4) | Story | 常见问题更新 | 资料 | ST-001、ST-003 |
| ST-010 (US-D5) | Story | 故障排除更新 | 资料 | ST-001、ST-003 |
| ST-011 (US-D6) | Story | SDK参考更新 | 资料 | ST-001~ST-004 |
| ST-012 (US-D7) | Story | 开发指南更新 | 资料 | ST-001~ST-004 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/story-list.md:17-30 -->
<!-- @comment: story-list 的 Story 清单给出 12 个 Story 的 US 编号/描述/组件，据此生成任务列表表格 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/story-list.md:213-228 -->
<!-- @comment: story-list 依赖关系表给出各 Story depends_on，据此填写任务依赖列 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:19-30 -->
<!-- @comment: 影响分析列出各仓新增/修改模块，据此确定各 Story 所属仓库 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/stories/ST-013/proposal.md:3-15 -->
<!-- @comment: ST-013 proposal 给出 Node.js Story 信息，据此新增 ST-013 (US-A6) 任务行 -->
<!-- @source: INFERENCE -->
<!-- @comment: 依据用户在资料评审检查点2的反馈补充 Node.js 仓，仓库地址待提供 -->

# 9 测试建议

功能测试：

- Java/Python 分别以 `cn-southwest-2` 构造 `ControlPlaneClient`。
- 调用 `listCoreRuntimes` / `list_core_runtimes`，断言 HTTP 200 与 `total` 字段。
- 注入已建 client 场景验证：Python 传入 `sync_client` 与 `async_client` 时跳过构建。

异常测试：

- 缺失 AK/SK 时断言凭据异常。
- 非法 endpoint 时断言连接异常。
- `verify_ssl=False` 与 CA 路径两种配置分别验证。

兼容性测试：

- Java `core`+`service` 全量回归，期望 143 通过。
- Python `service`+`utils` 全量回归，期望 295 通过。
- 存量 façade 方法抽样调用，断言签名与返回不变。

安全测试：

- 断言日志中不出现 AK/SK 明文。
- 断言默认 TLS 校验开启。

性能测试：

- 连续调用 100 次只读接口，观察连接复用与超时行为。

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/design-artifacts/FE2026112500229_template.md:557-565 -->
<!-- @comment: 模板要求给出功能、异常、性能、可靠、安全测试建议，据此组织测试场景 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/description/agentarts-control-plane-reuse-sdd.md:164-203 -->
<!-- @comment: 设计文档给出联调结果与 4 个 ops 接口验证数据，据此编写功能与兼容性测试建议 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/feature-impact-analysis.md:48-57 -->
<!-- @comment: 影响分析列出凭据泄露风险，据此补充安全测试场景 -->

# 附录

## 需求分解

| US编号 | US描述 | 工作量(人天，含开发者自测) |
| --- | --- | --- |
| US-A1 | Python 控制面 raw 通道 ControlPlaneClient 与导出 | 5 |
| US-A2 | Python 依赖升版与 lock 刷新 | 2 |
| US-A3 | Java 控制面 raw 通道模块与 ControlPlaneClient | 6 |
| US-A4 | Java root POM 与 BOM 注册及版本升级 | 3 |
| US-A5 | 双仓存量回归与只读联调验证 | 5 |
| US-A6 | Node.js 控制面 raw 通道 ControlPlaneClient（仓库待提供） | 5（待仓库确认） |
| US-D1 | 快速入门更新 | 2 |
| US-D2 | 用户指南更新 | 3 |
| US-D3 | API参考更新 | 4 |
| US-D4 | 常见问题更新 | 2 |
| US-D5 | 故障排除更新 | 3 |
| US-D6 | SDK参考更新 | 3 |
| US-D7 | 开发指南更新 | 3 |

<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/story-list.md:17-30 -->
<!-- @comment: story-list 的 Story 清单给出 12 个 US 编号与描述，据此生成需求分解表格行 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/stories/ST-001/proposal.md:33-40 -->
<!-- @comment: ST-001 影响范围表显示新增类与导出为中等功能，据此估算 5 人天 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/stories/ST-002/proposal.md:121-126 -->
<!-- @comment: ST-002 仅改 pyproject 与 lock 属配置变更，据此估算 2 人天 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/stories/ST-003/proposal.md:205-212 -->
<!-- @comment: ST-003 新增 Java 模块与类属中等功能，据此估算 6 人天 -->
<!-- @source: INFERENCE -->
<!-- @comment: 资料 Story 工作量按文档复杂度（示例数/配置项数）在 2-4 人天区间估算 -->
<!-- @source: changes/FE2026112500229-agentarts-union-sdk/.ai/stories/ST-013/proposal.md:3-15 -->
<!-- @comment: ST-013 为 Node.js 仓同构新增 raw 通道，参照 Java/Python 估算 5 人天（仓库待确认） -->
