#!/bin/bash

echo "🚀 Starting Auction Microservices (No Kafka Mode)"
echo "=================================================="
echo ""
echo "This will start all services EXCEPT Kafka/Zookeeper."
echo "Most functionality will work, but async events won't be published."
echo ""

# Stop everything first
echo "🛑 Stopping any running services..."
docker compose down 2>/dev/null

echo ""
echo "🏗️  Building services..."
docker compose -f docker-compose-no-kafka.yml build

echo ""
echo "🚀 Starting services..."
docker compose -f docker-compose-no-kafka.yml up -d

echo ""
echo "⏳ Waiting for services to be healthy (30 seconds)..."
sleep 30

echo ""
echo "📊 Service Status:"
docker compose -f docker-compose-no-kafka.yml ps

echo ""
echo "✅ Services started!"
echo ""
echo "🌐 Access Points:"
echo "  • API Gateway:      http://localhost:8080"
echo "  • Eureka Dashboard: http://localhost:8761"
echo "  • Zipkin Tracing:   http://localhost:9411"
echo ""
echo "📋 View logs:"
echo "  docker compose -f docker-compose-no-kafka.yml logs -f"
echo ""
echo "🧪 Test endpoints:"
echo "  curl http://localhost:8080/actuator/health"
echo "  curl http://localhost:8761"
echo ""
echo "📖 See TESTING_GUIDE.md for API examples"
