#!/bin/bash

echo "🔄 Stopping failed containers..."
docker compose stop eureka-server zookeeper kafka 2>/dev/null || true
docker compose rm -f eureka-server zookeeper kafka 2>/dev/null || true

echo "🏗️  Rebuilding eureka-server image..."
docker compose build eureka-server

echo "🚀 Starting infrastructure services..."
docker compose up -d zookeeper
echo "⏳ Waiting for Zookeeper to be healthy..."
sleep 10

docker compose up -d kafka
echo "⏳ Waiting for Kafka to be healthy..."
sleep 15

docker compose up -d eureka-server
echo "⏳ Waiting for Eureka to be healthy..."
sleep 10

echo ""
echo "✅ Services restarted! Checking status..."
docker compose ps

echo ""
echo "📋 To view logs:"
echo "  docker compose logs -f eureka-server"
echo "  docker compose logs -f zookeeper"
echo "  docker compose logs -f kafka"
