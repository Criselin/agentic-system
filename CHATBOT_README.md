# ReAct Agent 客服机器人使用指南

## 项目简介

本项目基于 **Spring AI Alibaba** 框架构建，实现了一个智能客服机器人，采用 **ReAct (Reasoning + Acting)** 设计模式。该机器人可以通过推理和工具调用来回答用户问题，支持订单查询、产品信息查询、常见问题解答等功能。

## 技术架构

### 核心技术栈
- **Spring Boot 3.2.0**
- **Spring AI Alibaba 1.0.0-M2**
- **Spring AI 1.0.0-M3** (OpenAI 支持)
- **Java 17**

### Agent 设计模式

项目支持多种 Agent 设计模式，当前已实现：

1. **ReAct Pattern** (Reasoning + Acting)
   - 结合推理和行动
   - 通过 Thought → Action → Observation 循环解决问题
   - 适合需要多步骤推理和工具调用的场景

未来计划支持：
- Chain of Thought (思维链)
- Plan-Execute (计划执行)
- Reflection (反思)

### 代码组织结构

```
com.enterprise.ai
├── agent
│   ├── core                    # Agent 核心接口
│   │   ├── Agent.java          # Agent 基础接口
│   │   ├── Tool.java           # 工具接口
│   │   └── model/              # 数据模型
│   └── pattern
│       └── react               # ReAct 模式实现
│           └── ReActAgent.java
├── chatbot                     # 客服机器人实现
│   ├── controller              # REST API 控制器
│   ├── service                 # 业务逻辑
│   ├── tools                   # 客服工具集
│   │   ├── OrderQueryTool.java     # 订单查询
│   │   ├── ProductQueryTool.java   # 产品查询
│   │   ├── FAQTool.java           # 常见问题
│   │   └── HumanHandoffTool.java  # 人工转接
│   └── model                   # 请求/响应模型
└── config                      # 配置类
    └── LLMConfig.java          # LLM 配置
```

## LLM 支持

### 支持的 LLM 提供商

1. **OpenAI**
   - GPT-4o
   - GPT-4-turbo
   - GPT-3.5-turbo

2. **Azure OpenAI**
   - 完全兼容 OpenAI API
   - 支持企业级部署

### 配置方法

#### 1. 使用 OpenAI

在 `.env` 文件中配置：

```bash
LLM_PROVIDER=openai
OPENAI_API_KEY=sk-your-api-key-here
OPENAI_MODEL=gpt-4o
```

或使用环境变量启动：

```bash
export OPENAI_API_KEY=sk-your-api-key-here
mvn spring-boot:run -Dspring-boot.run.profiles=openai
```

#### 2. 使用 Azure OpenAI

在 `.env` 文件中配置：

```bash
LLM_PROVIDER=azure
AZURE_OPENAI_API_KEY=your-azure-api-key
AZURE_OPENAI_ENDPOINT=https://your-resource.openai.azure.com
AZURE_OPENAI_DEPLOYMENT=gpt-4
```

或使用环境变量启动：

```bash
export AZURE_OPENAI_API_KEY=your-azure-api-key
export AZURE_OPENAI_ENDPOINT=https://your-resource.openai.azure.com
mvn spring-boot:run -Dspring-boot.run.profiles=azure
```

## 快速开始

### 1. 环境准备

```bash
# 克隆项目
git clone <repository-url>
cd agentic-system

# 复制环境变量配置文件
cp .env.example .env

# 编辑 .env 文件，配置你的 API Key
vim .env
```

### 2. 启动服务

```bash
# 编译项目
mvn clean install

# 启动应用（使用 OpenAI）
mvn spring-boot:run

# 或启动应用（使用 Azure OpenAI）
mvn spring-boot:run -Dspring-boot.run.profiles=azure
```

### 3. 测试 API

服务启动后，访问：http://localhost:8080/api

#### 健康检查

```bash
curl http://localhost:8080/api/v1/chatbot/health
```

#### 获取机器人信息

```bash
curl http://localhost:8080/api/v1/chatbot/info
```

#### 发送消息（整体回复）

```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我想查询订单 ORD001234 的状态",
    "sessionId": "test-session-001",
    "userId": "user-123"
  }'
```

## API 文档

### POST `/api/v1/chatbot/chat`

发送消息到客服机器人（整体回复，非流式）

**请求体：**

```json
{
  "message": "用户消息内容",
  "sessionId": "会话ID（可选）",
  "userId": "用户ID（可选）"
}
```

**响应：**

```json
{
  "sessionId": "session-uuid",
  "message": "机器人回复内容",
  "success": true,
  "steps": [
    {
      "stepNumber": 1,
      "thought": "我需要查询订单状态",
      "action": "order_query",
      "actionInput": "ORD001234",
      "observation": "订单详情...",
      "type": "ACTION"
    }
  ],
  "executionTime": 1234,
  "timestamp": "2024-01-19T10:30:00"
}
```

### GET `/api/v1/chatbot/health`

检查机器人服务状态

**响应：**
```
Chatbot is available
```

### GET `/api/v1/chatbot/info`

获取机器人信息

**响应：**
```
Agent: customer_service_bot - 智能客服机器人，使用 ReAct 模式提供客户服务
```

## 客服机器人功能

### 支持的工具（Tools）

1. **订单查询 (order_query)**
   - 查询订单状态
   - 查看物流信息
   - 预计送达时间

2. **产品查询 (product_query)**
   - 查询产品信息
   - 价格和库存
   - 产品规格

3. **常见问题 (faq)**
   - 退货政策
   - 配送时效
   - 支付方式
   - 发票相关
   - 售后服务

4. **人工转接 (human_handoff)**
   - 转接到人工客服
   - 创建服务工单

### 使用示例

#### 示例 1：查询订单

```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "帮我查一下订单 ORD001234 的物流信息"
  }'
```

机器人会：
1. 理解用户意图（查询订单）
2. 调用 `order_query` 工具
3. 返回订单状态和物流信息

#### 示例 2：产品咨询

```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "iPhone 15 Pro 有哪些颜色？多少钱？"
  }'
```

机器人会：
1. 识别产品名称
2. 调用 `product_query` 工具
3. 返回产品详细信息

#### 示例 3：常见问题

```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "你们的退货政策是什么？"
  }'
```

机器人会：
1. 理解问题类型
2. 调用 `faq` 工具
3. 返回退货政策说明

#### 示例 4：复杂对话

```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我想买 MacBook，请问有什么推荐？另外能介绍一下退货政策吗？",
    "sessionId": "multi-turn-session"
  }'
```

机器人会：
1. 分析多个需求
2. 依次调用 `product_query` 和 `faq` 工具
3. 整合信息给出完整回答

## ReAct 模式工作原理

ReAct Agent 通过以下循环过程工作：

```
Question: 用户问题
  ↓
Thought: 思考要做什么
  ↓
Action: 决定使用哪个工具
  ↓
Action Input: 工具的输入参数
  ↓
Observation: 工具执行结果
  ↓
[重复 Thought → Action → Observation]
  ↓
Final Answer: 最终答案
```

### 示例执行流程

用户问题：**"帮我查一下订单 ORD001234"**

```
Step 1:
Thought: 用户想查询订单状态，我需要使用订单查询工具
Action: order_query
Action Input: ORD001234
Observation: 订单号: ORD001234
            状态: 配送中
            预计送达: 2024-01-20 18:00
            物流公司: 顺丰速运

Step 2:
Thought: 我已经获取到订单信息，可以给用户答复了
Final Answer: 您的订单 ORD001234 目前状态是配送中，
              预计将于 2024-01-20 18:00 送达，
              物流公司为顺丰速运。
```

## 开发指南

### 添加新的工具

1. 创建工具类，实现 `Tool` 接口：

```java
@Component
public class MyCustomTool implements Tool {

    @Override
    public String getName() {
        return "my_tool";
    }

    @Override
    public String getDescription() {
        return "工具描述";
    }

    @Override
    public String execute(String input) {
        // 实现工具逻辑
        return "执行结果";
    }
}
```

2. 在 `CustomerServiceChatbotService` 中注册工具：

```java
List<Tool> tools = Arrays.asList(
    orderQueryTool,
    productQueryTool,
    faqTool,
    humanHandoffTool,
    myCustomTool  // 添加新工具
);
```

### 实现其他 Agent 模式

参考 `ReActAgent` 的实现，创建新的 Agent 模式：

```java
public class ChainOfThoughtAgent implements Agent {
    @Override
    public AgentResponse execute(AgentRequest request) {
        // 实现 CoT 逻辑
    }
}
```

## 性能优化建议

1. **启用缓存**
   - LLM 响应缓存已默认启用
   - 相同问题会直接返回缓存结果

2. **调整超时和重试**
   ```yaml
   agentic:
     orchestrator:
       default-timeout: 30000
       max-iterations: 5
     llm:
       max-retries: 3
   ```

3. **使用合适的模型**
   - 简单问题：gpt-3.5-turbo
   - 复杂推理：gpt-4o

## 故障排查

### 常见问题

1. **API Key 无效**
   ```
   错误：401 Unauthorized
   解决：检查 .env 文件中的 API Key 是否正确
   ```

2. **连接超时**
   ```
   错误：Connection timeout
   解决：检查网络连接，或增加超时时间
   ```

3. **工具执行失败**
   ```
   错误：Unknown action: xxx
   解决：确保工具已正确注册到 Agent
   ```

### 日志级别

调整日志级别以获取更多调试信息：

```yaml
logging:
  level:
    com.enterprise.ai: DEBUG
    org.springframework.ai: DEBUG
```

## 后续计划

- [ ] 实现 SSE 流式响应
- [ ] 添加会话记忆功能
- [ ] 实现多轮对话上下文管理
- [ ] 添加更多客服工具
- [ ] 实现其他 Agent 设计模式
- [ ] 集成向量数据库进行知识检索
- [ ] 添加可观测性支持 (Langfuse)

## 贡献指南

欢迎提交 Issue 和 Pull Request！

## 许可证

MIT License
