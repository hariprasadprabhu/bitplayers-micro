# Auction Microservices End-to-End Guide

This document explains the complete flow of the project: how to run it, what each microservice does, how data moves, and how to use tooling like **Zipkin**, **Swagger/OpenAPI**, **Eureka**, and **Actuator**.

## 1. System Overview

The platform is split into independent services, each with its own PostgreSQL database:

1. **api-gateway (8080)**: Single entry point, JWT validation, request routing.
2. **eureka-server (8761)**: Service registry/discovery.
3. **auth-service (8081)**: Authentication, JWT issuance/refresh, OTP and password flows.
4. **tournament-service (8082)**: Tournament settings and registration configuration.
5. **team-service (8083)**: Team management and purse calculations.
6. **player-service (8084)**: Player registration, approval, status transitions.
7. **auction-service (8085)**: Auction pool, selling/resetting/requeue logic.
8. **kafka (9092)** + **zookeeper (2181)**: Event-driven communication.
9. **zipkin (9411)**: Distributed tracing UI.

Architecture style:
- **Synchronous calls**: HTTP + OpenFeign (service-to-service).
- **Asynchronous calls**: Kafka events (choreography workflow).
- **Security**: JWT-first at gateway; forwarded user context headers for downstream services.

## 2. Ports and URLs

| Component | Port | URL |
|---|---:|---|
| API Gateway | 8080 | http://localhost:8080 |
| Eureka Dashboard | 8761 | http://localhost:8761 |
| Zipkin UI | 9411 | http://localhost:9411 |
| Auth Service | 8081 | http://localhost:8081 |
| Tournament Service | 8082 | http://localhost:8082 |
| Team Service | 8083 | http://localhost:8083 |
| Player Service | 8084 | http://localhost:8084 |
| Auction Service | 8085 | http://localhost:8085 |
| Kafka Broker | 9092 | localhost:9092 |
| Postgres Auth DB | 5433 | localhost:5433 |
| Postgres Tournament DB | 5434 | localhost:5434 |
| Postgres Team DB | 5435 | localhost:5435 |
| Postgres Player DB | 5436 | localhost:5436 |
| Postgres Auction DB | 5437 | localhost:5437 |

## 3. How Requests Flow

### 3.1 Client Request Path

1. Client calls API Gateway (`:8080`).
2. Gateway route matches path (`/api/auth/**`, `/api/tournaments/**`, etc.).
3. `JwtAuthenticationFilter` validates Bearer token for protected routes.
4. Gateway forwards request to target service via Eureka (`lb://service-name`).
5. Gateway injects headers (`X-User-Email`, `X-User-Role`, `X-Auth-Token`) for downstream auth context.
6. Service processes request, persists in its own DB, optionally emits Kafka events.

### 3.2 Security Model

- **Auth service** validates JWT directly.
- Other services use a `GatewayAuthFilter`:
  - Primary mode: trust forwarded headers from gateway.
  - Fallback mode: validate direct JWT if request bypasses gateway.
- Public routes include auth/register/login flows, selected public tournament/player routes, actuator, and Swagger endpoints.

## 4. Core Business Flows

## 4.1 Player Approval -> Auction Pool Auto-Promotion

1. Admin approves player in `player-service`.
2. Player status becomes `APPROVED`.
3. `player-service` publishes `player-approved`.
4. `auction-service` consumes event and adds player to auction pool as `UPCOMING`.

Related reverse flows:
- `player-rejected` -> remove from auction pool.
- `player-deleted` -> remove from auction pool.

## 4.2 Sell Player (Auction Saga)

Entry API: `POST /api/auction-players/{id}/sell`

Flow:
1. `auction-service` fetches team purse info synchronously from `team-service` (Feign).
2. Validates base price, max bid per player, available purse, slots.
3. Commits local `SOLD` state in auction DB.
4. Publishes `auction-player-sold`.
5. `team-service` consumes -> deducts purse.
6. `player-service` consumes -> marks player `SOLD`.

Compensation intent:
- `auction-service` listens for `purse-deduction-failed` and rolls back to `UPCOMING`.
- In current code, `team-service` contains a TODO for publishing this failure event, so full compensation publish path is not fully wired yet.

## 4.3 Tournament Settings Update

1. Tournament is updated in `tournament-service`.
2. Service publishes `tournament-settings-updated`.
3. `team-service` recalculates or resets purses.
4. `auction-service` updates base prices for upcoming auction players.

## 4.4 Tournament Deletion

1. `tournament-service` deletes tournament and publishes `tournament-deleted`.
2. Consumers react:
   - `team-service`: delete teams + purses.
   - `player-service`: delete players.
   - `auction-service`: delete auction pool data.

## 5. Kafka Topics Used

- `player-approved`
- `player-rejected`
- `player-deleted`
- `auction-player-sold`
- `auction-player-unsold`
- `auction-player-reset`
- `auction-reset`
- `tournament-settings-updated`
- `tournament-deleted`
- `team-deleted`
- `purse-deduction-failed` (consumer present in auction-service)

## 6. Running the Platform

### 6.1 Full mode (with Kafka)

```bash
cd /home/hari/proj/auction-microservices
mvn clean package -DskipTests
docker compose up -d
docker compose ps
```

### 6.2 No-Kafka mode (for basic functional testing)

```bash
cd /home/hari/proj/auction-microservices
docker compose -f docker-compose-no-kafka.yml up -d --build
docker compose -f docker-compose-no-kafka.yml ps
```

In no-Kafka mode, synchronous APIs work, but async event propagation is limited.

## 7. How to Use Swagger/OpenAPI

Springdoc is enabled in business services. Open these directly:

| Service | Swagger UI | OpenAPI JSON |
|---|---|---|
| Auth | http://localhost:8081/swagger-ui/index.html | http://localhost:8081/v3/api-docs |
| Tournament | http://localhost:8082/swagger-ui/index.html | http://localhost:8082/v3/api-docs |
| Team | http://localhost:8083/swagger-ui/index.html | http://localhost:8083/v3/api-docs |
| Player | http://localhost:8084/swagger-ui/index.html | http://localhost:8084/v3/api-docs |
| Auction | http://localhost:8085/swagger-ui/index.html | http://localhost:8085/v3/api-docs |

Tip: Test APIs through gateway (`:8080`) for real authentication/routing behavior.

## 8. How to Use Zipkin (Distributed Tracing)

### 8.1 Open Zipkin

```text
http://localhost:9411
```

### 8.2 Generate traffic

Example (login + protected call):

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"Test123!"}'
```

Then call any protected endpoint with returned bearer token.

### 8.3 Inspect traces

1. In Zipkin UI, click **Run Query**.
2. Open a trace.
3. Observe cross-service spans: gateway -> service -> downstream calls/events.
4. Use trace timings to identify latency bottlenecks and failures.

Tracing config is enabled across gateway and business services with Micrometer + Brave + Zipkin reporter.

## 9. Other Useful Runtime Tools

### 9.1 Eureka Dashboard

- URL: `http://localhost:8761`
- Use it to confirm all services are registered and healthy.

### 9.2 Actuator Health

Gateway health:

```bash
curl http://localhost:8080/actuator/health
```

Service health examples:

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
curl http://localhost:8084/actuator/health
curl http://localhost:8085/actuator/health
```

### 9.3 Quick status script in repo

```bash
./check-status.sh
```

## 10. Technology Stack and How It Works Together

- **Java 21 + Spring Boot 3.4.x**: core runtime for each service.
- **Spring Cloud 2024.x**:
  - Gateway for edge routing and filtering.
  - Eureka for discovery and load-balanced service URLs (`lb://`).
  - OpenFeign for synchronous service-to-service HTTP.
- **Spring Security + JWT (jjwt)**:
  - Token creation/validation in auth.
  - Gateway enforces token on protected routes.
  - Downstream services consume propagated identity headers.
- **Spring Data JPA + PostgreSQL**:
  - Each microservice owns its schema/database.
  - `ddl-auto: update` for schema evolution in local/dev.
- **Spring Kafka**:
  - Async domain events between bounded contexts.
  - Enables eventual consistency and loose coupling.
- **Micrometer Tracing + Zipkin**:
  - Trace/span propagation across HTTP service chain.
  - Observability for latency debugging and flow visibility.
- **Docker Compose**:
  - One-command local environment with infra + all services.

## 11. Suggested End-to-End Validation Flow

1. Register/login user via gateway.
2. Create tournament.
3. Create teams for tournament.
4. Register players.
5. Approve players -> confirm auto-appearance in auction pool.
6. Sell a player -> confirm team purse deduction + player SOLD status.
7. Update tournament settings -> confirm purse/base-price recalculation paths.
8. Inspect full request trace in Zipkin and service registration in Eureka.

This sequence exercises both synchronous (gateway/feign) and asynchronous (Kafka) paths end to end.
