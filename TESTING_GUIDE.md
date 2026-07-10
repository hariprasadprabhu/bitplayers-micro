# Testing Your Auction Microservices App

## 🎯 Quick Testing Options

### Option 1: Test Without Kafka (Recommended for Basic Testing)
Since Kafka/Zookeeper is failing, you can test most functionality without them.
Kafka is only needed for async events (player approvals, auction events, etc.)

**Create a minimal docker-compose for testing:**
```bash
# Use the provided file
docker compose -f docker-compose-no-kafka.yml up -d
```

This starts:
- ✅ All PostgreSQL databases  
- ✅ Eureka Server (now fixed!)
- ✅ Zipkin (tracing)
- ✅ All microservices (they'll work without Kafka for sync operations)

**What works:**
- User authentication & registration
- Creating tournaments, teams, players
- Most CRUD operations
- API Gateway routing

**What won't work:**
- Kafka event publishing (but services will log errors and continue)
- Cross-service async updates

---

### Option 2: Fix Zookeeper & Run Everything
If you need full event-driven functionality:

```bash
# Run the test script to debug Zookeeper
sudo ./test-zookeeper.sh

# Then share the logs to fix the issue
```

---

### Option 3: Test Individual Services Locally
Run services outside Docker with local profiles:

```bash
# Start just the databases
docker compose up -d postgres-auth postgres-tournament postgres-team postgres-player postgres-auction

# Run a service locally (e.g., auth-service)
cd auth-service
../mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

---

## 🧪 Testing Workflow

### 1. Start Core Services
```bash
docker compose -f docker-compose-no-kafka.yml up -d
```

### 2. Check Health
```bash
docker compose ps
curl http://localhost:8761  # Eureka Dashboard
curl http://localhost:8080/actuator/health  # API Gateway
```

### 3. Test Authentication
```bash
# Register a user
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "Test123!",
    "username": "testuser"
  }'

# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "Test123!"
  }'
```

### 4. Test Other Services
Use the JWT token from login to access protected endpoints.

---

## 📊 Service Ports

- **8080** - API Gateway (main entry point)
- **8761** - Eureka Dashboard
- **9411** - Zipkin Tracing
- **5433** - postgres-auth
- **5434** - postgres-tournament  
- **5435** - postgres-team
- **5436** - postgres-player
- **5437** - postgres-auction

---

## 🔍 Monitoring

```bash
# View all logs
docker compose logs -f

# View specific service
docker compose logs -f auth-service

# View Eureka registered services
open http://localhost:8761
```

---

## 💡 Tips

1. **Kafka events will fail gracefully** - Services log errors but continue working
2. **Use Zipkin** to trace requests across services: http://localhost:9411
3. **Check Eureka** to see which services registered: http://localhost:8761
4. **API Gateway** handles authentication & routing to all services

---

## 🐛 If Issues Persist

```bash
# Clean restart
docker compose down -v
docker compose -f docker-compose-no-kafka.yml up -d --build

# Check logs
docker compose logs -f
```
