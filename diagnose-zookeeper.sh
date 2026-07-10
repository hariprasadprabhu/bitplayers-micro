#!/bin/bash

echo "🔍 Diagnosing Zookeeper Issue"
echo "============================="
echo ""

# Stop everything
echo "1️⃣ Stopping all services..."
docker compose down 2>/dev/null

echo ""
echo "2️⃣ Removing potentially corrupted Zookeeper volume..."
docker volume rm auction-microservices_zookeeper-data 2>/dev/null || true
docker volume rm auction-microservices_kafka-data 2>/dev/null || true

echo ""
echo "3️⃣ Pulling fresh Zookeeper image..."
docker pull confluentinc/cp-zookeeper:7.6.0

echo ""
echo "4️⃣ Starting Zookeeper alone (no healthcheck)..."
docker run -d \
  --name zookeeper-test \
  --network bridge \
  -p 2181:2181 \
  -e ZOOKEEPER_CLIENT_PORT=2181 \
  -e ZOOKEEPER_TICK_TIME=2000 \
  confluentinc/cp-zookeeper:7.6.0

echo ""
echo "⏳ Waiting 15 seconds for Zookeeper to start..."
sleep 15

echo ""
echo "📊 Container Status:"
docker ps -a | grep zookeeper-test

echo ""
echo "📋 Zookeeper Logs:"
docker logs zookeeper-test 2>&1 | tail -50

echo ""
echo "🧪 Testing Zookeeper Connection:"
(echo "ruok" | nc localhost 2181 2>/dev/null && echo " ✅ Zookeeper responded!") || echo " ❌ No response"

echo ""
echo "🧹 Cleaning up test container..."
docker stop zookeeper-test 2>/dev/null
docker rm zookeeper-test 2>/dev/null

echo ""
echo "================================================================"
echo "If you saw logs above, the issue is clear."
echo "If Zookeeper responded with 'imok', then it works!"
echo "================================================================"
