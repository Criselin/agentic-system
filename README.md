# Agentic System - 企业级 AI Agent 平台

基于 Spring AI Alibaba 构建的企业级智能体系统，支持多场景、多模型、可编排的 AI Agent 能力。

## 系统概述

Agentic System 是一个统一的 AI Agent 平台，为企业提供智能服务支撑层。通过配置化方式向各业务线输出智能对话、任务编排等核心能力，降低试点与接入门槛，支持小步快跑的验证与迭代。

### 核心特性

- **多执行模式**: 支持 ReAct、Plan-and-Execute、Reflection 三种执行模式
- **配置驱动**: 通过 YAML 配置定义 Agent 行为，零代码快速部署
- **工具生态**: 基于 MCP (Model Context Protocol) 的动态工具注册与发现
- **知识增强**: RAG 服务支持知识分区管理和引用溯源
- **记忆管理**: 短期记忆、长期档案、事件记忆的混合策略
- **可观测性**: 全链路追踪、性能指标、成本统计（集成 Langfuse）
- **高可用**: 支持多模型路由、降级、重试、缓存等机制

## 系统架构

```
┌─────────────────────────────────────────────────────────────┐
│                        客户端层                              │
│                    业务应用 / API 调用                        │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                        接入层                                │
│              API Gateway (鉴权/路由/SSE/WS)                  │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                        编排层                                │
│         Orchestrator (编排引擎) | Config Manager             │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                        能力层                                │
│  LLM Gateway | MCP Registry+Server | RAG | Memory Service   │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                      可观测层                                │
│           Trace/Metrics | Evaluation | Testing               │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                        存储层                                │
│              Cache | Vector DB | RDS (MySQL/PG)              │
└─────────────────────────────────────────────────────────────┘
```

### 核心组件

| 层级 | 模块 | 职责 |
|------|------|------|
| **接入层** | API Gateway | 请求路由、会话管理、SSE/WebSocket 支持 |
| **编排层** | Orchestrator | ReAct 循环、意图路由、状态管理、重试/降级 |
| | Config Manager | 配置管理、版本控制、热更新 |
| **能力层** | LLM Gateway | 多模型封装、路由/回退、缓存、并发控制 |
| | MCP Server Registry | 工具服务发现、动态注册、健康检查 |
| | RAG Service | 文档索引、检索/重排、引用生成 |
| | Memory Service | 短期/长期/事件记忆管理 |

## 快速开始

### 前置要求

- Java 17+
- Maven 3.6+
- Docker & Docker Compose
- OpenAI API Key

### 1. 启动基础设施

```bash
# 启动 MySQL、Redis、Qdrant
docker-compose up -d

# 验证服务状态
docker-compose ps
```

### 2. 配置环境变量

创建 `.env` 文件：

```bash
# OpenAI API
OPENAI_API_KEY=your_openai_api_key

# Database
DB_PASSWORD=root

# Redis
REDIS_PASSWORD=

# Qdrant
QDRANT_API_KEY=

# Langfuse (可选)
LANGFUSE_ENABLED=false
LANGFUSE_PUBLIC_KEY=
LANGFUSE_SECRET_KEY=
LANGFUSE_HOST=https://cloud.langfuse.com
```

### 3. 构建并运行

```bash
# 构建项目
mvn clean package -DskipTests

# 运行应用
mvn spring-boot:run

# 或者运行打包后的 jar
java -jar target/agentic-system-1.0.0-SNAPSHOT.jar
```

应用将在 `http://localhost:8080` 启动。

### 4. 验证安装

```bash
# 健康检查
curl http://localhost:8080/api/v1/agents/health

# 列出所有 Agent
curl http://localhost:8080/api/v1/agents

# 获取特定 Agent 配置
curl http://localhost:8080/api/v1/agents/customer_service_agent
```

## 使用示例

### 基本对话

```bash
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "sessionId": "session-123",
    "userId": "user-456",
    "content": "我的WiFi连接不上，怎么办？"
  }'
```

响应示例：

```json
{
  "requestId": "req-789",
  "timestamp": "2025-11-05T07:30:00Z",
  "content": "根据您的问题，我建议按以下步骤排查：\n1. 检查路由器电源是否正常\n2. 重启路由器\n3. 检查WiFi密码是否正确\n...",
  "citations": [
    {
      "source": "tech_support",
      "title": "WiFi故障排查指南",
      "snippet": "常见WiFi连接问题的解决方案...",
      "score": 0.92
    }
  ],
  "traceId": "trace-abc"
}
```

### 流式响应

```bash
curl -N http://localhost:8080/api/v1/agents/chat/stream \
  -G \
  --data-urlencode "agentId=customer_service_agent" \
  --data-urlencode "sessionId=session-123" \
  --data-urlencode "content=推荐一款适合家庭使用的路由器"
```

## Agent 配置

### Agent 配置示例

在 `config/agents/` 目录下创建 YAML 文件：

```yaml
agentId: "customer_service_agent"
name: "智能客服助手"
description: "为客户提供产品咨询、故障诊断和问题解决服务"

capabilities:
  subAgents:
    - "product_qa"
    - "trouble_shooting"
    - "product_recommend"
  ragPartitions:
    - "product_docs"
    - "tech_support"
    - "faq"
  memoryScope: "user"
  mcpServers:
    - "business_api_server"
    - "diagnostic_tool_server"

loopStrategy:
  mode: "REACT"              # REACT | PLAN_EXECUTE | REFLECTION
  maxIterations: 5
  timeout: 30000
  observeModel: "gpt-4o-mini"
  synthesizeModel: "gpt-4o"
```

### SubAgent 配置示例

在 `config/subagents/` 目录下创建 YAML 文件：

```yaml
subAgentId: "trouble_shooting"
name: "故障诊断专家"
description: "专门处理WiFi和网络设备的故障诊断"

capabilities:
  - "故障诊断"
  - "配置问题排查"

dependencies:
  requiredTools:
    - "trouble_shooting_api"
    - "config_check_api"
  mcpServers:
    - "diagnostic_tool_server"
  ragPartitions:
    - "tech_support"

llmConfig:
  model: "gpt-4o-mini"
  temperature: 0.3
  maxTokens: 1000

promptTemplate:
  system: "你是WiFi故障诊断专家，基于工具结果分析问题并给出解决方案。"
  user: "用户问题: {userQuery}\n诊断结果: {toolResults}"
```

### MCP Server 配置示例

在 `config/mcp-servers/` 目录下创建 YAML 文件：

```yaml
serverId: "business_api_server"
name: "业务API服务器"
description: "提供产品查询、订单查询等业务API工具"

endpoint: "http://localhost:8081/mcp"

healthCheck:
  endpoint: "/health"
  interval: 30000
  timeout: 5000

tools:
  - toolId: "product_search"
    name: "产品搜索"
    description: "根据关键词搜索产品信息"
    parameters:
      query:
        type: "string"
        description: "搜索关键词"
    required:
      - "query"
```

## 执行模式

### 1. ReAct 模式

Think → Act → Observe 循环，适合需要动态调整的场景（如客服问答、故障诊断）。

```yaml
loopStrategy:
  mode: "REACT"
  maxIterations: 5
  observeModel: "gpt-4o-mini"
  synthesizeModel: "gpt-4o"
```

### 2. Plan-and-Execute 模式

先规划步骤，再依次执行，适合步骤明确的任务（如数据分析报告生成）。

```yaml
loopStrategy:
  mode: "PLAN_EXECUTE"
  maxIterations: 10
  planModel: "gpt-4o"
  synthesizeModel: "gpt-4o"
```

### 3. Reflection 模式

生成 → 批判 → 改进循环，适合需要高质量输出的场景（如重要文案、合同审核）。

```yaml
loopStrategy:
  mode: "REFLECTION"
  maxReflections: 2
  generateModel: "gpt-4o"
  critiqueModel: "gpt-4o"
  critiquePrompt: "评估答案的准确性、完整性和逻辑性"
```

## RAG 知识库管理

### 索引文档

```java
ragService.indexDocument(
    content,           // 文档内容
    "product_manual",  // 来源
    "product_docs",    // 分区
    metadata           // 元数据
);
```

### 检索知识

```java
RAGResult result = ragService.search(
    "WiFi连接问题",     // 查询
    List.of("tech_support", "faq"),  // 分区
    5                  // Top-K
);
```

### 知识分区

```
企业知识库
├─ 产品知识库 (product_docs)
│  ├─ 路由器系列
│  ├─ 摄像头系列
│  └─ 智能家居系列
├─ 技术支持库 (tech_support)
│  ├─ 故障诊断手册
│  └─ 配置指南
└─ FAQ集合 (faq)
```

## Memory 记忆管理

### 记忆类型

- **短期记忆 (Short Term)**: 最近 N 轮对话摘要
- **长期档案 (Profile)**: 用户偏好、设备信息等
- **事件记忆 (Episodic)**: 可检索的历史片段

### 使用示例

```java
// 解析上下文
String context = memoryService.resolveContext(
    sessionId, 
    userId, 
    2000  // Token 预算
);

// 保存记忆
memoryService.upsert(MemoryItem.builder()
    .type(MemoryType.PROFILE)
    .scope(MemoryScope.USER)
    .key("preferred_language")
    .text("中文")
    .build());

// 搜索事件记忆
List<MemoryItem> memories = memoryService.searchEpisodicMemory(
    userId, 
    "WiFi问题", 
    3
);
```

## API 文档

### 核心端点

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | `/api/v1/agents/chat` | 发送对话请求 |
| GET | `/api/v1/agents/chat/stream` | 流式对话 |
| GET | `/api/v1/agents` | 列出所有 Agent |
| GET | `/api/v1/agents/{agentId}` | 获取 Agent 配置 |
| POST | `/api/v1/agents/{agentId}` | 创建/更新 Agent |
| GET | `/api/v1/agents/health` | 健康检查 |

### 请求格式

```json
{
  "agentId": "string",
  "sessionId": "string",
  "userId": "string",
  "content": "string",
  "data": {},
  "locale": "zh-CN",
  "metadata": {},
  "stream": false,
  "timeout": 30000
}
```

### 响应格式

```json
{
  "requestId": "string",
  "timestamp": "2025-11-05T07:30:00Z",
  "content": "string",
  "format": "text",
  "structured": {
    "intent": "string",
    "entities": {},
    "confidence": 0.95
  },
  "actions": [],
  "citations": [
    {
      "source": "string",
      "title": "string",
      "snippet": "string",
      "score": 0.92
    }
  ],
  "traceId": "string",
  "metadata": {}
}
```

## 开发指南

### 项目结构

```
agentic-system/
├── src/main/java/com/enterprise/ai/
│   ├── AgenticSystemApplication.java
│   ├── config/                    # 配置类
│   │   ├── RedisConfig.java
│   │   └── WebConfig.java
│   ├── controller/                # API 控制器
│   │   └── AgentController.java
│   ├── domain/                    # 领域模型
│   │   ├── RequestEnvelope.java
│   │   ├── ResponseEnvelope.java
│   │   ├── AgentContext.java
│   │   └── config/                # 配置模型
│   │       ├── AgentConfig.java
│   │       ├── SubAgentConfig.java
│   │       └── MCPServerConfig.java
│   └── service/                   # 服务层
│       ├── llm/                   # LLM 服务
│       │   └── LLMGateway.java
│       ├── mcp/                   # MCP 服务
│       │   └── MCPServerRegistry.java
│       ├── orchestrator/          # 编排服务
│       │   └── Orchestrator.java
│       ├── rag/                   # RAG 服务
│       │   └── RAGService.java
│       ├── memory/                # 记忆服务
│       │   └── MemoryService.java
│       └── config/                # 配置管理
│           └── ConfigurationManager.java
├── src/main/resources/
│   └── application.yml
├── config/                        # Agent 配置
│   ├── agents/
│   ├── subagents/
│   └── mcp-servers/
├── docker-compose.yml
├── pom.xml
└── README.md
```

### 添加新的 Agent

1. 在 `config/agents/` 创建 YAML 配置文件
2. 定义 capabilities、loopStrategy 等
3. 重启应用或等待热更新生效
4. 通过 API 调用新 Agent

### 添加新的工具

1. 在 `config/mcp-servers/` 创建 MCP Server 配置
2. 定义工具的 schema 和参数
3. 实现工具的实际执行逻辑
4. 在 Agent 配置中引用该 MCP Server

## 配置参数

### 应用配置

| 参数 | 默认值 | 描述 |
|------|--------|------|
| `agentic.config.base-path` | `./config` | 配置文件基础路径 |
| `agentic.config.reload-interval` | `60000` | 配置重载间隔（毫秒） |
| `agentic.orchestrator.default-timeout` | `30000` | 默认超时时间 |
| `agentic.orchestrator.max-iterations` | `5` | 最大迭代次数 |
| `agentic.llm.default-model` | `gpt-4o` | 默认 LLM 模型 |
| `agentic.llm.fallback-model` | `gpt-4o-mini` | 降级模型 |
| `agentic.llm.max-retries` | `3` | 最大重试次数 |
| `agentic.llm.cache-enabled` | `true` | 是否启用缓存 |
| `agentic.rag.top-k` | `5` | 检索 Top-K |
| `agentic.rag.similarity-threshold` | `0.7` | 相似度阈值 |
| `agentic.memory.short-term-window` | `10` | 短期记忆窗口 |
| `agentic.memory.max-token-budget` | `2000` | 最大 Token 预算 |

## 监控与运维

### 健康检查

```bash
curl http://localhost:8080/actuator/health
```

### 指标监控

```bash
curl http://localhost:8080/actuator/metrics
curl http://localhost:8080/actuator/prometheus
```

### 日志级别调整

在 `application.yml` 中配置：

```yaml
logging:
  level:
    root: INFO
    com.enterprise.ai: DEBUG
    org.springframework.ai: DEBUG
```

## 故障排查

### 常见问题

**Q: Agent 响应超时**
- 检查 LLM API 是否可用
- 增加 `timeout` 配置
- 检查工具调用是否正常

**Q: 配置未生效**
- 确认配置文件格式正确
- 检查配置文件路径
- 等待配置重载或重启应用

**Q: 向量检索无结果**
- 确认 Qdrant 服务正常
- 检查文档是否已索引
- 调整相似度阈值

## 性能优化

### LLM 调用优化

- 启用缓存减少重复调用
- 使用更快的模型（如 gpt-4o-mini）
- 并行执行独立的工具调用

### 知识检索优化

- 合理设置 Top-K 值
- 启用重排序提升精度
- 定期清理过期文档

### 记忆管理优化

- 设置合理的 TTL
- 定期压缩短期记忆
- 控制 Token 预算

## 贡献指南

欢迎提交 Issue 和 Pull Request！

## 许可证

MIT License

## 联系方式

- 项目负责人: Web 部门 AI 团队
- 技术支持: [support@example.com](mailto:support@example.com)
- 文档: [https://docs.example.com](https://docs.example.com)

---

**注意**: 本项目处于活跃开发中，API 可能会有变动。建议关注版本更新日志。
