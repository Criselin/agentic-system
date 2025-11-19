# ReAct Agent 客服机器人 API 使用示例

## 基础配置

### 1. 配置环境变量

创建 `.env` 文件：

```bash
# OpenAI 配置
LLM_PROVIDER=openai
OPENAI_API_KEY=sk-your-api-key-here
OPENAI_MODEL=gpt-4o

# 或使用 Azure OpenAI
# LLM_PROVIDER=azure
# AZURE_OPENAI_API_KEY=your-azure-key
# AZURE_OPENAI_ENDPOINT=https://your-resource.openai.azure.com
# AZURE_OPENAI_DEPLOYMENT=gpt-4
```

### 2. 启动服务

```bash
# 使用 OpenAI
mvn spring-boot:run

# 或使用 Azure OpenAI
mvn spring-boot:run -Dspring-boot.run.profiles=azure
```

## API 端点

### 基础 URL
```
http://localhost:8080/api
```

## 完整示例

### 1. 健康检查

**请求：**
```bash
curl http://localhost:8080/api/v1/chatbot/health
```

**响应：**
```
Chatbot is available
```

---

### 2. 获取机器人信息

**请求：**
```bash
curl http://localhost:8080/api/v1/chatbot/info
```

**响应：**
```
Agent: customer_service_bot - 智能客服机器人，使用 ReAct 模式提供客户服务
```

---

### 3. 订单查询示例

**请求：**
```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我想查询订单 ORD001234 的物流信息",
    "sessionId": "session-001",
    "userId": "user-123"
  }'
```

**响应：**
```json
{
  "sessionId": "session-001",
  "message": "您的订单 ORD001234 目前状态是配送中，预计将于 2024-01-20 18:00 送达。物流公司为顺丰速运，快递单号是 SF1234567890，当前位置在您的城市配送中心。",
  "success": true,
  "steps": [
    {
      "stepNumber": 1,
      "thought": "用户想查询订单状态，我需要使用订单查询工具",
      "action": "order_query",
      "actionInput": "ORD001234",
      "observation": "订单号: ORD001234\n状态: 配送中\n预计送达: 2024-01-20 18:00\n物流公司: 顺丰速运\n快递单号: SF1234567890\n当前位置: 您的城市配送中心",
      "type": "ACTION",
      "timestamp": "2024-01-19T10:30:00"
    },
    {
      "stepNumber": 2,
      "thought": "我现在知道最终答案了",
      "action": "Final Answer",
      "observation": "您的订单 ORD001234 目前状态是配送中...",
      "type": "FINAL",
      "timestamp": "2024-01-19T10:30:02"
    }
  ],
  "executionTime": 2145,
  "timestamp": "2024-01-19T10:30:02"
}
```

---

### 4. 产品查询示例

**请求：**
```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "iPhone 15 Pro 有什么颜色？价格多少？",
    "sessionId": "session-002"
  }'
```

**响应：**
```json
{
  "sessionId": "session-002",
  "message": "iPhone 15 Pro 有四种颜色可选：深空黑、银色、金色和深紫色。价格为 ¥7999 起，具体价格根据容量不同而有所差异（128GB / 256GB / 512GB / 1TB）。目前有货，可以购买。",
  "success": true,
  "steps": [
    {
      "stepNumber": 1,
      "thought": "用户想了解 iPhone 15 Pro 的颜色和价格，我需要查询产品信息",
      "action": "product_query",
      "actionInput": "iPhone 15 Pro",
      "observation": "产品名称: iPhone 15 Pro\n价格: ¥7999\n库存: 有货\n规格:\n  - 颜色: 深空黑、银色、金色、深紫色\n  - 容量: 128GB / 256GB / 512GB / 1TB\n  - 屏幕: 6.1英寸 OLED 超视网膜 XDR 显示屏\n特色功能:\n  - A17 Pro 芯片\n  - 4800万像素主摄\n  - 钛金属设计",
      "type": "ACTION",
      "timestamp": "2024-01-19T10:31:00"
    }
  ],
  "executionTime": 1823,
  "timestamp": "2024-01-19T10:31:01"
}
```

---

### 5. 常见问题查询

**请求：**
```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "你们的退货政策是什么？"
  }'
```

**响应：**
```json
{
  "sessionId": "auto-generated-uuid",
  "message": "我们的退货政策如下：\n1. 商品自签收之日起7天内可无理由退货\n2. 商品必须保持原包装完整，不影响二次销售\n3. 定制商品、特价商品不支持退货\n4. 退货需要提供订单号和退货原因\n5. 退款将在收到退货后3-5个工作日内处理\n\n如需退货，请联系客服或在订单页面申请退货。",
  "success": true,
  "steps": [
    {
      "stepNumber": 1,
      "thought": "用户询问退货政策，我需要查询常见问题",
      "action": "faq",
      "actionInput": "退货政策",
      "observation": "退货政策：\n1. 商品自签收之日起7天内可无理由退货...",
      "type": "ACTION"
    }
  ],
  "executionTime": 1456,
  "timestamp": "2024-01-19T10:32:00"
}
```

---

### 6. 复杂多步骤查询

**请求：**
```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我想买 MacBook Pro，请介绍一下产品，另外我想了解一下配送时效",
    "sessionId": "session-multi-turn"
  }'
```

**响应：**
```json
{
  "sessionId": "session-multi-turn",
  "message": "MacBook Pro 14英寸的信息如下：\n- 价格：¥14999\n- 处理器：Apple M3 芯片\n- 内存：16GB / 32GB\n- 存储：512GB / 1TB SSD\n- 屏幕：14.2英寸 Liquid 视网膜 XDR 显示屏\n- 电池续航：最长 17 小时\n- 目前有货\n\n关于配送时效：\n- 标准配送：2-3个工作日送达\n- 快速配送：24小时内送达（部分城市）\n- 次日达：当日下午3点前下单，次日送达\n\n具体配送时间以订单页面显示为准。",
  "success": true,
  "steps": [
    {
      "stepNumber": 1,
      "thought": "用户想了解 MacBook Pro 的信息，我先查询产品详情",
      "action": "product_query",
      "actionInput": "MacBook Pro",
      "observation": "产品名称: MacBook Pro 14英寸\n价格: ¥14999\n库存: 有货...",
      "type": "ACTION"
    },
    {
      "stepNumber": 2,
      "thought": "用户还想了解配送时效，我需要查询常见问题",
      "action": "faq",
      "actionInput": "配送时效",
      "observation": "配送时效说明：\n1. 标准配送：下单后2-3个工作日送达...",
      "type": "ACTION"
    }
  ],
  "executionTime": 3124,
  "timestamp": "2024-01-19T10:33:00"
}
```

---

### 7. 人工客服转接

**请求：**
```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我需要和人工客服通话，有个复杂问题需要处理"
  }'
```

**响应：**
```json
{
  "sessionId": "auto-generated-uuid",
  "message": "好的，我正在为您转接人工客服。\n\n当前排队人数: 3人\n预计等待时间: 2-3分钟\n\n您也可以：\n1. 拨打客服热线：400-XXX-XXXX (7×24小时)\n2. 在线留言：我们会在2小时内回复\n3. 发送邮件至：service@example.com\n\n请稍候，客服人员会尽快为您服务。",
  "success": true,
  "steps": [
    {
      "stepNumber": 1,
      "thought": "用户需要人工客服，我应该转接到人工服务",
      "action": "human_handoff",
      "actionInput": "用户有复杂问题需要处理",
      "observation": "正在为您转接人工客服...",
      "type": "ACTION"
    }
  ],
  "executionTime": 892,
  "timestamp": "2024-01-19T10:34:00"
}
```

---

## Python 示例

```python
import requests
import json

# API 配置
BASE_URL = "http://localhost:8080/api"
CHAT_ENDPOINT = f"{BASE_URL}/v1/chatbot/chat"

def chat(message, session_id=None, user_id=None):
    """发送消息到客服机器人"""
    payload = {
        "message": message,
        "sessionId": session_id,
        "userId": user_id
    }

    response = requests.post(
        CHAT_ENDPOINT,
        headers={"Content-Type": "application/json"},
        data=json.dumps(payload)
    )

    return response.json()

# 示例使用
if __name__ == "__main__":
    # 查询订单
    result = chat("帮我查询订单 ORD001234")
    print("机器人回复:", result["message"])
    print("执行时间:", result["executionTime"], "ms")

    # 产品咨询
    result = chat("iPhone 15 Pro 多少钱？")
    print("\n机器人回复:", result["message"])

    # 常见问题
    result = chat("退货政策是什么？")
    print("\n机器人回复:", result["message"])
```

---

## JavaScript (Node.js) 示例

```javascript
const axios = require('axios');

const BASE_URL = 'http://localhost:8080/api';
const CHAT_ENDPOINT = `${BASE_URL}/v1/chatbot/chat`;

async function chat(message, sessionId = null, userId = null) {
  try {
    const response = await axios.post(CHAT_ENDPOINT, {
      message: message,
      sessionId: sessionId,
      userId: userId
    });

    return response.data;
  } catch (error) {
    console.error('Error:', error.response?.data || error.message);
    throw error;
  }
}

// 示例使用
(async () => {
  // 查询订单
  let result = await chat('帮我查询订单 ORD001234');
  console.log('机器人回复:', result.message);
  console.log('执行时间:', result.executionTime, 'ms');

  // 产品咨询
  result = await chat('MacBook Pro 有什么规格？');
  console.log('\n机器人回复:', result.message);

  // 查看执行步骤
  console.log('\n执行步骤:');
  result.steps.forEach(step => {
    console.log(`Step ${step.stepNumber}:`);
    console.log(`  Thought: ${step.thought}`);
    console.log(`  Action: ${step.action}`);
    console.log(`  Observation: ${step.observation.substring(0, 100)}...`);
  });
})();
```

---

## cURL 测试脚本

创建 `test_chatbot.sh`：

```bash
#!/bin/bash

BASE_URL="http://localhost:8080/api"

echo "=== 测试 1: 健康检查 ==="
curl -s "${BASE_URL}/v1/chatbot/health"
echo -e "\n"

echo "=== 测试 2: 订单查询 ==="
curl -s -X POST "${BASE_URL}/v1/chatbot/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "查询订单 ORD001234"
  }' | jq '.message'
echo -e "\n"

echo "=== 测试 3: 产品查询 ==="
curl -s -X POST "${BASE_URL}/v1/chatbot/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "iPhone 15 Pro 有什么颜色？"
  }' | jq '.message'
echo -e "\n"

echo "=== 测试 4: 常见问题 ==="
curl -s -X POST "${BASE_URL}/v1/chatbot/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "退货政策"
  }' | jq '.message'
echo -e "\n"
```

运行测试：
```bash
chmod +x test_chatbot.sh
./test_chatbot.sh
```

---

## 错误处理

### 无效请求

**请求：**
```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": ""
  }'
```

**响应：**
```json
{
  "sessionId": null,
  "message": "抱歉，服务暂时不可用。请稍后再试。",
  "success": false,
  "error": "Message cannot be empty",
  "executionTime": null,
  "timestamp": "2024-01-19T10:35:00"
}
```

### 服务不可用

当 LLM 服务不可用时：

```json
{
  "sessionId": "session-id",
  "message": "抱歉，服务暂时不可用。请稍后再试或联系人工客服。",
  "success": false,
  "error": "LLM call failed after 3 retries",
  "executionTime": 9234,
  "timestamp": "2024-01-19T10:36:00"
}
```

---

## 性能指标

典型响应时间：
- 简单查询（单工具调用）：1-2 秒
- 复杂查询（多工具调用）：2-4 秒
- 最大迭代次数：5 次
- 超时时间：30 秒

## 最佳实践

1. **使用会话ID**：保持会话连续性
   ```json
   {
     "message": "继续上次的对话",
     "sessionId": "same-session-id"
   }
   ```

2. **错误处理**：检查 `success` 字段
   ```javascript
   if (response.success) {
     console.log(response.message);
   } else {
     console.error('Error:', response.error);
   }
   ```

3. **调试**：查看 `steps` 了解执行过程
   ```javascript
   response.steps.forEach(step => {
     console.log(`${step.action}: ${step.observation}`);
   });
   ```

## 支持

如有问题，请查看：
- [CHATBOT_README.md](./CHATBOT_README.md) - 详细文档
- [README.md](./README.md) - 项目概述
- GitHub Issues - 报告问题
