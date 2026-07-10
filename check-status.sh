#!/bin/bash
echo "📊 Current Service Status"
echo "========================="
docker compose ps
echo ""
echo "🔍 Quick Health Check:"
echo "  • API Gateway:      $(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/actuator/health 2>/dev/null || echo 'Not reachable')"
echo "  • Eureka:           $(curl -s -o /dev/null -w '%{http_code}' http://localhost:8761 2>/dev/null || echo 'Not reachable')"
echo "  • Zipkin:           $(curl -s -o /dev/null -w '%{http_code}' http://localhost:9411 2>/dev/null || echo 'Not reachable')"
