#!/bin/bash

echo "🧹 Cleaning up old zookeeper..."
docker compose down zookeeper
docker volume rm auction-microservices_zookeeper-data 2>/dev/null || true

echo ""
echo "🐛 Starting Zookeeper in debug mode (no healthcheck)..."
docker compose -f docker-compose-debug.yml up -d zookeeper

echo ""
echo "⏳ Waiting 10 seconds for startup..."
sleep 10

echo ""
echo "📊 Container status:"
docker compose -f docker-compose-debug.yml ps zookeeper

echo ""
echo "📋 Last 30 lines of logs:"
docker compose -f docker-compose-debug.yml logs --tail=30 zookeeper

echo ""
echo "🔍 Testing Zookeeper connection:"
echo "ruok" | nc localhost 2181 && echo " ✅ Zookeeper is responding!" || echo " ❌ Zookeeper not responding"

echo ""
echo "🧪 If Zookeeper is running, test with:"
echo "  echo ruok | nc localhost 2181"
