# 部署和运行指南

## 环境要求

- **Java**: JDK 17 或更高版本
- **Maven**: 3.6+
- **网络**: 需要访问 Maven Central 和 Spring 仓库
- **LLM API**: OpenAI API Key 或 Azure OpenAI 配置

## 在本地环境运行

### 1. 克隆代码

```bash
git clone <repository-url>
cd agentic-system
git checkout claude/spring-ai-agent-chatbot-016bSovfHtVGD1YzqUmz17t2
```

### 2. 配置环境变量

```bash
# 复制配置模板
cp .env.example .env

# 编辑 .env 文件
vim .env
```

**使用 OpenAI：**
```bash
LLM_PROVIDER=openai
OPENAI_API_KEY=sk-your-openai-api-key-here
OPENAI_MODEL=gpt-4o
```

**使用 Azure OpenAI：**
```bash
LLM_PROVIDER=azure
AZURE_OPENAI_API_KEY=your-azure-api-key
AZURE_OPENAI_ENDPOINT=https://your-resource.openai.azure.com
AZURE_OPENAI_DEPLOYMENT=gpt-4
```

### 3. 编译项目

```bash
mvn clean install -DskipTests
```

### 4. 运行应用

**方式 1: 使用 Maven**
```bash
# 使用 OpenAI
mvn spring-boot:run

# 使用 Azure OpenAI
mvn spring-boot:run -Dspring-boot.run.profiles=azure
```

**方式 2: 使用 JAR**
```bash
# 打包
mvn clean package -DskipTests

# 运行
java -jar target/agentic-system-1.0.0-SNAPSHOT.jar
```

**方式 3: 指定环境变量**
```bash
export OPENAI_API_KEY=sk-xxx
export OPENAI_MODEL=gpt-4o
mvn spring-boot:run
```

### 5. 验证服务

服务启动后（默认端口 8080），访问：

```bash
# 健康检查
curl http://localhost:8080/api/v1/chatbot/health

# 应该返回: Chatbot is available
```

### 6. 测试聊天功能

```bash
curl -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我想查询订单 ORD001234 的状态"
  }'
```

## Docker 部署（推荐）

### 1. 创建 Dockerfile

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app
COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /app/target/agentic-system-1.0.0-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 2. 构建镜像

```bash
docker build -t agentic-chatbot:latest .
```

### 3. 运行容器

```bash
docker run -d \
  -p 8080:8080 \
  -e OPENAI_API_KEY=sk-your-key \
  -e OPENAI_MODEL=gpt-4o \
  -e LLM_PROVIDER=openai \
  --name chatbot \
  agentic-chatbot:latest
```

### 4. 查看日志

```bash
docker logs -f chatbot
```

## 使用 Docker Compose

创建 `docker-compose.chatbot.yml`：

```yaml
version: '3.8'

services:
  chatbot:
    build: .
    ports:
      - "8080:8080"
    environment:
      - LLM_PROVIDER=${LLM_PROVIDER:-openai}
      - OPENAI_API_KEY=${OPENAI_API_KEY}
      - OPENAI_MODEL=${OPENAI_MODEL:-gpt-4o}
      - AZURE_OPENAI_API_KEY=${AZURE_OPENAI_API_KEY}
      - AZURE_OPENAI_ENDPOINT=${AZURE_OPENAI_ENDPOINT}
      - AZURE_OPENAI_DEPLOYMENT=${AZURE_OPENAI_DEPLOYMENT}
    env_file:
      - .env
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/api/v1/chatbot/health"]
      interval: 30s
      timeout: 10s
      retries: 3
```

启动：
```bash
docker-compose -f docker-compose.chatbot.yml up -d
```

## 故障排查

### 问题 1: Maven 依赖下载失败

**错误信息：**
```
Could not transfer artifact ... from/to central: repo.maven.apache.org
```

**解决方案：**
1. 检查网络连接
2. 配置 Maven 镜像（如阿里云）
3. 使用 VPN/代理

**配置阿里云镜像：**
编辑 `~/.m2/settings.xml`：
```xml
<mirrors>
  <mirror>
    <id>aliyun</id>
    <mirrorOf>central</mirrorOf>
    <url>https://maven.aliyun.com/repository/central</url>
  </mirror>
</mirrors>
```

### 问题 2: OpenAI API 连接失败

**错误信息：**
```
401 Unauthorized
```

**解决方案：**
1. 检查 API Key 是否正确
2. 确认 API Key 有足够的额度
3. 检查 OPENAI_BASE_URL 配置

### 问题 3: 端口冲突

**错误信息：**
```
Port 8080 is already in use
```

**解决方案：**
修改 `application.yml` 中的端口：
```yaml
server:
  port: 8081  # 改为其他端口
```

或使用环境变量：
```bash
mvn spring-boot:run -Dserver.port=8081
```

### 问题 4: Java 版本不匹配

**错误信息：**
```
Unsupported class file major version
```

**解决方案：**
确保使用 Java 17 或更高版本：
```bash
java -version
# 应该显示: openjdk version "17.x.x" 或更高
```

## 性能优化

### 1. JVM 参数优化

```bash
java -Xms512m -Xmx2g \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -jar target/agentic-system-1.0.0-SNAPSHOT.jar
```

### 2. 调整线程池

编辑 `application.yml`：
```yaml
spring:
  task:
    execution:
      pool:
        core-size: 4
        max-size: 16
        queue-capacity: 100
```

### 3. 启用缓存

已默认启用 LLM 响应缓存，可调整 TTL：
```yaml
agentic:
  llm:
    cache-enabled: true
    cache-ttl: 3600  # 秒
```

## 生产环境建议

### 1. 安全配置

- 使用 HTTPS（配置 SSL 证书）
- 设置 API 访问限流
- 添加身份验证
- 不要在代码中硬编码 API Key

### 2. 监控和日志

- 配置日志收集（ELK Stack）
- 启用 Actuator 监控端点
- 集成 Prometheus + Grafana
- 配置告警

### 3. 高可用部署

- 部署多个实例
- 使用负载均衡（Nginx/HAProxy）
- 配置健康检查
- 实现优雅关闭

### 4. 数据库配置（可选）

如果需要持久化会话：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/chatbot
    username: ${DB_USER}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: update
```

## 快速测试脚本

创建 `quick-test.sh`：

```bash
#!/bin/bash

echo "=== 启动服务测试 ==="

# 等待服务启动
sleep 5

# 健康检查
echo "1. 健康检查..."
curl -s http://localhost:8080/api/v1/chatbot/health
echo -e "\n"

# 测试订单查询
echo "2. 测试订单查询..."
curl -s -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "查询订单 ORD001234"}' | jq -r '.message'
echo -e "\n"

# 测试产品查询
echo "3. 测试产品查询..."
curl -s -X POST http://localhost:8080/api/v1/chatbot/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "iPhone 15 Pro 价格"}' | jq -r '.message'
echo -e "\n"

echo "=== 测试完成 ==="
```

运行：
```bash
chmod +x quick-test.sh
./quick-test.sh
```

## 常见使用场景

### 场景 1: 开发环境
```bash
export OPENAI_API_KEY=sk-xxx
mvn spring-boot:run
```

### 场景 2: 测试环境
```bash
mvn clean package -DskipTests
java -jar target/agentic-system-1.0.0-SNAPSHOT.jar \
     --spring.profiles.active=test
```

### 场景 3: 生产环境
```bash
docker-compose -f docker-compose.chatbot.yml up -d
# 配置 Nginx 反向代理
# 配置监控和告警
```

## 技术支持

- 查看详细文档：[CHATBOT_README.md](./CHATBOT_README.md)
- API 使用示例：[API_USAGE_EXAMPLES.md](./API_USAGE_EXAMPLES.md)
- 提交 Issue：GitHub Issues

## 下一步

1. ✅ 代码已完成并提交
2. 🔄 在有网络的环境中编译运行
3. 📝 测试所有功能
4. 🚀 部署到测试/生产环境
5. 📊 添加监控和日志
6. 🔧 根据需求添加新功能（SSE、会话记忆等）
