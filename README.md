# AuctionDeck – Microservices Architecture

## Overview

This project migrates the monolithic AuctionDeck cricket auction platform into **7 independent microservices**, each with its own PostgreSQL database, communicating through Apache Kafka.

---

## Architecture Diagram

```
                         ┌──────────────────────────┐
                         │      API Gateway :8080    │ ← All client requests
                         │  (Spring Cloud Gateway)   │
                         │  JWT Auth + Routing       │
                         └──────────┬───────────────┘
                                    │  lb:// (Eureka)
              ┌─────────────────────┼─────────────────────────┐
              │                     │                          │
     ┌────────▼────────┐  ┌─────────▼────────┐  ┌────────────▼────────┐
     │  auth-service   │  │tournament-service│  │   team-service      │
     │  :8081          │  │  :8082            │  │   :8083             │
     │  auth_db        │  │  tournament_db    │  │   team_db           │
     └─────────────────┘  └──────────────────┘  └─────────────────────┘
              │                     │                          │
     ┌────────▼────────┐  ┌─────────▼────────┐               │
     │  player-service │  │ auction-service  │               │
     │  :8084          │  │  :8085           │               │
     │  player_db      │  │  auction_db      │               │
     └─────────────────┘  └──────────────────┘               │
                                                              │
                         ┌────────────────────────────────────┘
                         │         Apache Kafka :9092
                         └────────────────────────────────────
```

---

## Service Ports

| Service              | Port | Database        |
|----------------------|------|-----------------|
| API Gateway          | 8080 | –               |
| Eureka Server        | 8761 | –               |
| Auth Service         | 8081 | auth_db (5433)  |
| Tournament Service   | 8082 | tournament_db (5434) |
| Team Service         | 8083 | team_db (5435)  |
| Player Service       | 8084 | player_db (5436)|
| Auction Service      | 8085 | auction_db (5437)|
| Kafka                | 9092 | –               |

---

## Kafka Topics & Event Flow

```
PLAYER LIFECYCLE
  player-service → [player-approved]      → auction-service (auto-adds to pool)
  player-service → [player-rejected]      → auction-service (removes from pool)
  player-service → [player-deleted]       → auction-service (removes from pool)

AUCTION SAGA (Choreography)
  auction-service → [auction-player-sold]    → team-service (deduct purse)
                                             → player-service (mark SOLD)
  auction-service → [auction-player-unsold]  → team-service (refund purse)
                                             → player-service (mark UNSOLD)
  auction-service → [auction-player-reset]   → team-service (refund if was sold)
                                             → player-service (reset to APPROVED)
  auction-service → [auction-reset]          → team-service (reset all purses)
                                             → player-service (bulk reset status)

COMPENSATION (Saga Rollback)
  team-service    → [purse-deduction-failed] → auction-service (rollback SOLD→UPCOMING)

TOURNAMENT EVENTS
  tournament-service → [tournament-settings-updated] → team-service (recalc purses)
                                                     → auction-service (update base prices)
  tournament-service → [tournament-deleted]          → team-service (delete teams+purses)
                                                     → player-service (delete players)
                                                     → auction-service (delete pool)

TEAM EVENTS
  team-service → [team-deleted] → auction-service (null out sold team refs)
```

---

## Sell Player Saga (Detailed)

```
Client → POST /api/auction-players/{id}/sell {teamId, soldPrice}
                │
                ▼ auction-service
    1. OpenFeign → team-service GET /api/team-purse/internal/team/{id}/tournament/{id}
    2. Validate: basePrice, maxBid, availableForBidding, slots
    3. [LOCAL DB COMMIT] Save AuctionPlayer status=SOLD
    4. Publish AuctionPlayerSoldEvent to Kafka
                │
         ┌──────┴──────┐
         ▼             ▼
   team-service   player-service
   (deduct purse) (mark SOLD)

   IF team-service fails:
   → publish PurseDeductionFailedEvent
   → auction-service rolls back to UPCOMING
```

---

## Running Locally

### Option 1: Docker Compose (all services)
```bash
cd /home/hari/proj/auction-microservices

# Build all services first
mvn clean package -DskipTests

# Start everything
docker-compose up -d

# Check health
docker-compose ps
```

### Option 2: Run services individually

1. **Start infrastructure** (Kafka, Zookeeper, PostgreSQL):
   ```bash
   docker-compose up -d zookeeper kafka kafka-init postgres-auth postgres-tournament postgres-team postgres-player postgres-auction
   ```

2. **Start Eureka** (required by all services):
   ```bash
   cd eureka-server && mvn spring-boot:run
   ```

3. **Start each service** (in order):
   ```bash
   # Terminal 1
   cd auth-service && mvn spring-boot:run

   # Terminal 2
   cd tournament-service && mvn spring-boot:run

   # Terminal 3
   cd team-service && mvn spring-boot:run

   # Terminal 4
   cd player-service && mvn spring-boot:run

   # Terminal 5
   cd auction-service && mvn spring-boot:run

   # Terminal 6
   cd api-gateway && mvn spring-boot:run
   ```

---

## API Endpoints (via Gateway at :8080)

### Auth
- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `GET  /api/auth/me`
- `POST /api/auth/send-otp`
- `POST /api/auth/verify-email`
- `POST /api/auth/forgot-password`
- `POST /api/auth/reset-password`

### Tournaments
- `GET    /api/tournaments`
- `POST   /api/tournaments`
- `GET    /api/tournaments/{id}`
- `PUT    /api/tournaments/{id}`
- `DELETE /api/tournaments/{id}`
- `GET    /api/tournaments/public/{id}`
- `PUT    /api/tournaments/{id}/registration-config`
- `GET    /api/tournaments/{id}/increment-rules`
- `POST   /api/tournaments/{id}/increment-rules`
- `GET    /api/tournaments/{id}/sponsors`
- `POST   /api/tournaments/{id}/sponsors`

### Teams
- `GET    /api/teams/tournament/{tournamentId}`
- `POST   /api/teams/tournament/{tournamentId}`
- `GET    /api/teams/{id}`
- `PUT    /api/teams/{id}`
- `DELETE /api/teams/{id}`
- `GET    /api/team-purse/tournament/{tournamentId}`
- `GET    /api/team-purse/team/{teamId}/tournament/{tournamentId}`

### Players
- `POST   /api/players/register/{tournamentId}` (public)
- `GET    /api/players/tournament/{tournamentId}`
- `POST   /api/players/tournament/{tournamentId}/bulk`
- `GET    /api/players/{id}`
- `PUT    /api/players/{id}`
- `DELETE /api/players/{id}`
- `PATCH  /api/players/{id}/approve`
- `PATCH  /api/players/{id}/reject`
- `POST   /api/players/bulk-approve`
- `POST   /api/players/bulk-reject`

### Auction
- `GET    /api/auction-players/tournament/{tournamentId}` (public)
- `POST   /api/auction-players/tournament/{tournamentId}`
- `GET    /api/auction-players/{id}`
- `PUT    /api/auction-players/{id}`
- `DELETE /api/auction-players/{id}`
- `POST   /api/auction-players/{id}/sell`
- `POST   /api/auction-players/{id}/unsold`
- `POST   /api/auction-players/tournament/{id}/requeue-unsold`
- `POST   /api/auction-players/tournament/{id}/reset`
- `POST   /api/auction-players/tournament/{id}/reset-all`

---

## Building Docker Images

```bash
# Build all modules
mvn clean package -DskipTests

# Build individual Docker images
docker build -t auction/eureka-server:1.0.0 ./eureka-server
docker build -t auction/api-gateway:1.0.0 ./api-gateway
docker build -t auction/auth-service:1.0.0 ./auth-service
docker build -t auction/tournament-service:1.0.0 ./tournament-service
docker build -t auction/team-service:1.0.0 ./team-service
docker build -t auction/player-service:1.0.0 ./player-service
docker build -t auction/auction-service:1.0.0 ./auction-service
```

