# API 使用示例

本文档提供了 Agentic System API 的详细使用示例。

## 目录

- [基础对话](#基础对话)
- [流式响应](#流式响应)
- [Agent 管理](#agent-管理)
- [高级用例](#高级用例)

## 基础对话

### 简单问答

```bash
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "content": "你好，我想了解一下你们的路由器产品"
  }'
```

响应：

```json
{
  "requestId": "req-123456",
  "timestamp": "2025-11-05T07:30:00Z",
  "content": "您好！我们提供多款路由器产品，包括家用路由器、企业级路由器和游戏路由器。请问您主要用于什么场景？这样我可以为您推荐最合适的产品。",
  "traceId": "trace-abc123"
}
```

### 带会话上下文的对话

```bash
# 第一轮对话
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "sessionId": "session-001",
    "userId": "user-123",
    "content": "我家有100平米，需要什么样的路由器？"
  }'

# 第二轮对话（使用相同的 sessionId）
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "sessionId": "session-001",
    "userId": "user-123",
    "content": "价格大概多少？"
  }'
```

### 故障诊断示例

```bash
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "sessionId": "session-002",
    "userId": "user-456",
    "content": "我的WiFi连接不上，路由器指示灯一直闪红色",
    "data": {
      "deviceModel": "Router-X1000",
      "purchaseDate": "2024-06-15"
    }
  }'
```

响应（带引用）：

```json
{
  "requestId": "req-789012",
  "timestamp": "2025-11-05T07:35:00Z",
  "content": "根据您描述的情况，红色指示灯闪烁通常表示路由器无法连接到互联网。建议您按以下步骤排查：\n\n1. 检查网线是否插好\n2. 重启光猫和路由器\n3. 检查宽带账号是否欠费\n4. 如果问题持续，请联系运营商确认线路状态",
  "citations": [
    {
      "source": "tech_support",
      "title": "路由器指示灯状态说明",
      "snippet": "红色指示灯闪烁：表示WAN口无法获取IP地址或无法连接到互联网...",
      "score": 0.95
    },
    {
      "source": "faq",
      "title": "常见WiFi连接问题",
      "snippet": "如果路由器指示灯异常，首先检查物理连接...",
      "score": 0.88
    }
  ],
  "traceId": "trace-def456"
}
```

## 流式响应

### 使用 Server-Sent Events (SSE)

```bash
curl -N http://localhost:8080/api/v1/agents/chat/stream \
  -G \
  --data-urlencode "agentId=customer_service_agent" \
  --data-urlencode "sessionId=session-003" \
  --data-urlencode "content=推荐一款适合家庭使用的路由器"
```

响应（流式）：

```
id: 0
event: message
data: 推荐

id: 1
event: message
data: 您使用

id: 2
event: message
data: Router-X2000

...
```

### JavaScript 客户端示例

```javascript
const eventSource = new EventSource(
  'http://localhost:8080/api/v1/agents/chat/stream?' +
  'agentId=customer_service_agent&' +
  'sessionId=session-003&' +
  'content=推荐一款适合家庭使用的路由器'
);

eventSource.onmessage = (event) => {
  console.log('Received:', event.data);
};

eventSource.onerror = (error) => {
  console.error('Error:', error);
  eventSource.close();
};
```

## Agent 管理

### 列出所有 Agent

```bash
curl http://localhost:8080/api/v1/agents
```

响应：

```json
[
  {
    "agentId": "customer_service_agent",
    "name": "智能客服助手",
    "description": "为客户提供产品咨询、故障诊断和问题解决服务",
    "capabilities": {
      "subAgents": ["product_qa", "trouble_shooting", "product_recommend"],
      "ragPartitions": ["product_docs", "tech_support", "faq"],
      "memoryScope": "user",
      "mcpServers": ["business_api_server", "diagnostic_tool_server"]
    },
    "loopStrategy": {
      "mode": "REACT",
      "maxIterations": 5,
      "timeout": 30000
    }
  }
]
```

### 获取特定 Agent 配置

```bash
curl http://localhost:8080/api/v1/agents/customer_service_agent
```

### 创建或更新 Agent

```bash
curl -X POST http://localhost:8080/api/v1/agents/my_custom_agent \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "my_custom_agent",
    "name": "我的自定义助手",
    "description": "自定义的AI助手",
    "capabilities": {
      "subAgents": ["product_qa"],
      "ragPartitions": ["product_docs"],
      "memoryScope": "session",
      "mcpServers": ["business_api_server"]
    },
    "loopStrategy": {
      "mode": "REACT",
      "maxIterations": 3,
      "timeout": 20000,
      "observeModel": "gpt-4o-mini",
      "synthesizeModel": "gpt-4o"
    }
  }'
```

### 健康检查

```bash
curl http://localhost:8080/api/v1/agents/health
```

响应：

```
OK
```

## 高级用例

### 1. 多轮对话与上下文管理

```bash
# 创建会话并设置用户偏好
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "sessionId": "session-advanced-001",
    "userId": "user-789",
    "content": "我想买一个路由器，预算2000元以内",
    "data": {
      "budget": 2000,
      "currency": "CNY"
    },
    "metadata": {
      "channel": "web",
      "language": "zh-CN"
    }
  }'

# 继续对话
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "sessionId": "session-advanced-001",
    "userId": "user-789",
    "content": "需要支持WiFi 6"
  }'

# 最终确认
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "sessionId": "session-advanced-001",
    "userId": "user-789",
    "content": "好的，就这款了，怎么购买？"
  }'
```

### 2. 带超时控制的请求

```bash
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent",
    "content": "详细介绍一下所有路由器产品",
    "timeout": 60000
  }'
```

### 3. 使用不同的执行模式

#### Plan-and-Execute 模式

创建一个使用 Plan-and-Execute 模式的 Agent：

```bash
curl -X POST http://localhost:8080/api/v1/agents/data_analyst_agent \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "data_analyst_agent",
    "name": "数据分析助手",
    "description": "执行数据分析任务",
    "capabilities": {
      "subAgents": ["data_processor"],
      "ragPartitions": ["data_docs"],
      "memoryScope": "session",
      "mcpServers": ["data_api_server"]
    },
    "loopStrategy": {
      "mode": "PLAN_EXECUTE",
      "maxIterations": 10,
      "timeout": 60000,
      "planModel": "gpt-4o",
      "synthesizeModel": "gpt-4o"
    }
  }'
```

#### Reflection 模式

创建一个使用 Reflection 模式的 Agent：

```bash
curl -X POST http://localhost:8080/api/v1/agents/content_writer_agent \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "content_writer_agent",
    "name": "内容创作助手",
    "description": "生成高质量内容",
    "capabilities": {
      "subAgents": [],
      "ragPartitions": ["writing_guides"],
      "memoryScope": "user",
      "mcpServers": []
    },
    "loopStrategy": {
      "mode": "REFLECTION",
      "maxReflections": 2,
      "generateModel": "gpt-4o",
      "critiqueModel": "gpt-4o",
      "critiquePrompt": "评估内容的准确性、完整性、逻辑性和可读性"
    }
  }'
```

### 4. 错误处理

```bash
# 缺少必需参数
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "customer_service_agent"
  }'
```

响应：

```json
{
  "requestId": "req-error-001",
  "content": "Content is required"
}
```

```bash
# Agent 不存在
curl -X POST http://localhost:8080/api/v1/agents/chat \
  -H "Content-Type: application/json" \
  -d '{
    "agentId": "non_existent_agent",
    "content": "Hello"
  }'
```

响应（404）：

```json
{
  "requestId": "req-error-002",
  "content": "Agent not found: non_existent_agent"
}
```

## Python 客户端示例

```python
import requests
import json

class AgenticClient:
    def __init__(self, base_url="http://localhost:8080/api/v1"):
        self.base_url = base_url
        self.session_id = None
    
    def chat(self, agent_id, content, user_id=None, data=None):
        """发送对话请求"""
        payload = {
            "agentId": agent_id,
            "content": content
        }
        
        if self.session_id:
            payload["sessionId"] = self.session_id
        
        if user_id:
            payload["userId"] = user_id
        
        if data:
            payload["data"] = data
        
        response = requests.post(
            f"{self.base_url}/agents/chat",
            json=payload
        )
        
        if response.status_code == 200:
            result = response.json()
            # 保存 session ID 用于后续对话
            if not self.session_id and "sessionId" in result:
                self.session_id = result["sessionId"]
            return result
        else:
            raise Exception(f"API Error: {response.status_code} - {response.text}")
    
    def list_agents(self):
        """列出所有 Agent"""
        response = requests.get(f"{self.base_url}/agents")
        return response.json()
    
    def get_agent(self, agent_id):
        """获取特定 Agent 配置"""
        response = requests.get(f"{self.base_url}/agents/{agent_id}")
        return response.json()

# 使用示例
client = AgenticClient()

# 第一轮对话
response1 = client.chat(
    agent_id="customer_service_agent",
    content="我想了解一下路由器产品",
    user_id="user-001"
)
print("回答:", response1["content"])

# 第二轮对话（自动使用相同的 session）
response2 = client.chat(
    agent_id="customer_service_agent",
    content="有什么推荐的吗？",
    user_id="user-001"
)
print("回答:", response2["content"])

# 列出所有 Agent
agents = client.list_agents()
for agent in agents:
    print(f"Agent: {agent['name']} ({agent['agentId']})")
```

## Node.js 客户端示例

```javascript
const axios = require('axios');

class AgenticClient {
  constructor(baseUrl = 'http://localhost:8080/api/v1') {
    this.baseUrl = baseUrl;
    this.sessionId = null;
  }

  async chat(agentId, content, userId = null, data = null) {
    const payload = {
      agentId,
      content
    };

    if (this.sessionId) {
      payload.sessionId = this.sessionId;
    }

    if (userId) {
      payload.userId = userId;
    }

    if (data) {
      payload.data = data;
    }

    try {
      const response = await axios.post(
        `${this.baseUrl}/agents/chat`,
        payload
      );

      if (!this.sessionId && response.data.sessionId) {
        this.sessionId = response.data.sessionId;
      }

      return response.data;
    } catch (error) {
      throw new Error(`API Error: ${error.response?.status} - ${error.message}`);
    }
  }

  async listAgents() {
    const response = await axios.get(`${this.baseUrl}/agents`);
    return response.data;
  }

  async getAgent(agentId) {
    const response = await axios.get(`${this.baseUrl}/agents/${agentId}`);
    return response.data;
  }
}

// 使用示例
(async () => {
  const client = new AgenticClient();

  // 第一轮对话
  const response1 = await client.chat(
    'customer_service_agent',
    '我想了解一下路由器产品',
    'user-001'
  );
  console.log('回答:', response1.content);

  // 第二轮对话
  const response2 = await client.chat(
    'customer_service_agent',
    '有什么推荐的吗？',
    'user-001'
  );
  console.log('回答:', response2.content);

  // 列出所有 Agent
  const agents = await client.listAgents();
  agents.forEach(agent => {
    console.log(`Agent: ${agent.name} (${agent.agentId})`);
  });
})();
```

## 监控和调试

### 查看应用健康状态

```bash
curl http://localhost:8080/actuator/health
```

### 查看指标

```bash
curl http://localhost:8080/actuator/metrics
```

### 查看 Prometheus 指标

```bash
curl http://localhost:8080/actuator/prometheus
```

## 最佳实践

1. **会话管理**: 为每个用户对话维护一个唯一的 `sessionId`，以保持上下文连续性
2. **错误处理**: 始终检查响应状态码并处理错误情况
3. **超时设置**: 根据任务复杂度设置合理的超时时间
4. **引用溯源**: 利用 `citations` 字段验证答案来源
5. **用户标识**: 提供 `userId` 以启用个性化记忆和偏好管理
6. **元数据**: 使用 `metadata` 字段传递额外的上下文信息

## 故障排查

### 问题: 连接被拒绝

```bash
curl: (7) Failed to connect to localhost port 8080: Connection refused
```

**解决方案**: 确保应用正在运行：

```bash
mvn spring-boot:run
```

### 问题: Agent 未找到

```json
{
  "content": "Agent not found: xxx"
}
```

**解决方案**: 检查 Agent 配置文件是否存在于 `config/agents/` 目录

### 问题: 响应超时

**解决方案**: 增加超时时间或检查 LLM API 连接

```json
{
  "timeout": 60000
}
```

## 更多资源

- [完整 API 文档](README.md#api-文档)
- [配置指南](README.md#agent-配置)
- [架构设计](README.md#系统架构)
