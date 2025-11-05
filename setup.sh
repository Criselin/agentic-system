#!/bin/bash

set -e

echo "=========================================="
echo "Agentic System - Environment Setup"
echo "=========================================="
echo ""

echo "Checking prerequisites..."

if ! command -v java &> /dev/null; then
    echo "❌ Java is not installed. Please install Java 17 or higher."
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}' | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "❌ Java version must be 17 or higher. Current version: $JAVA_VERSION"
    exit 1
fi
echo "✅ Java $JAVA_VERSION detected"

if ! command -v mvn &> /dev/null; then
    echo "❌ Maven is not installed. Please install Maven 3.6 or higher."
    exit 1
fi
echo "✅ Maven detected"

if ! command -v docker &> /dev/null; then
    echo "❌ Docker is not installed. Please install Docker."
    exit 1
fi
echo "✅ Docker detected"

if ! command -v docker-compose &> /dev/null; then
    echo "❌ Docker Compose is not installed. Please install Docker Compose."
    exit 1
fi
echo "✅ Docker Compose detected"

echo ""
echo "All prerequisites are satisfied!"
echo ""

if [ ! -f .env ]; then
    echo "Creating .env file..."
    cat > .env << 'EOF'
OPENAI_API_KEY=your_openai_api_key_here

DB_PASSWORD=root

REDIS_PASSWORD=

QDRANT_API_KEY=

LANGFUSE_ENABLED=false
LANGFUSE_PUBLIC_KEY=
LANGFUSE_SECRET_KEY=
LANGFUSE_HOST=https://cloud.langfuse.com

CONFIG_BASE_PATH=./config
EOF
    echo "✅ .env file created. Please update it with your API keys."
    echo ""
    echo "⚠️  IMPORTANT: You must set your OPENAI_API_KEY in the .env file!"
    echo ""
else
    echo "✅ .env file already exists"
    echo ""
fi

echo "Creating config directories..."
mkdir -p config/agents
mkdir -p config/subagents
mkdir -p config/mcp-servers
echo "✅ Config directories created"
echo ""

echo "Starting infrastructure services (MySQL, Redis, Qdrant)..."
docker-compose up -d

echo ""
echo "Waiting for services to be ready..."
sleep 10

echo "Checking service health..."

if docker-compose ps | grep -q "agentic-mysql.*Up"; then
    echo "✅ MySQL is running"
else
    echo "❌ MySQL failed to start"
fi

if docker-compose ps | grep -q "agentic-redis.*Up"; then
    echo "✅ Redis is running"
else
    echo "❌ Redis failed to start"
fi

if docker-compose ps | grep -q "agentic-qdrant.*Up"; then
    echo "✅ Qdrant is running"
else
    echo "❌ Qdrant failed to start"
fi

echo ""
echo "=========================================="
echo "Setup Complete!"
echo "=========================================="
echo ""
echo "Next steps:"
echo "1. Update the .env file with your OpenAI API key"
echo "2. Build the application: mvn clean package"
echo "3. Run the application: mvn spring-boot:run"
echo "4. Access the API at: http://localhost:8080/api"
echo ""
echo "To stop infrastructure services: docker-compose down"
echo "To view logs: docker-compose logs -f"
echo ""
