# POC Dating Application - Complete Project Walkthrough

> **Last Updated:** December 2025
> **Stack:** Java 21, Spring Boot 3.4, Vaadin 24, PostgreSQL 15, Redis 7, RabbitMQ

---

## 📖 Executive Summary

This is a **proof-of-concept dating application** built with a Java microservices architecture. The application demonstrates enterprise-grade patterns including event-driven communication, real-time messaging, and a sophisticated recommendation algorithm.

### Quick Stats

| Metric          | Value             |
|:----------------|:------------------|
| Services        | 7 microservices   |
| Database Tables | 15 tables         |
| API Routes      | 4 service paths   |
| UI Views        | 21 Vaadin views   |
| Technology      | 100% Java         |

---

## 🏗️ Architecture Overview

```
┌────────────────────────────────────────────────────────┐
│                    Vaadin UI (8090)                    │
│       Pure Java Web Interface - 21 Views               │
└──────────────────────────┬─────────────────────────────┘
                           │ REST/Feign
┌──────────────────────────▼─────────────────────────────┐
│                  API Gateway (8080)                    │
│        Request Routing • JWT Validation • Rate Limit   │
└──────────────────────────┬─────────────────────────────┘
                           │
        ┌──────────────────┼──────────────────┐
        │                  │                  │
┌───────▼──────┐  ┌───────▼──────┐  ┌───────▼──────┐
│ User Service │  │ Match Service│  │ Chat Service │
│    (8081)    │  │    (8082)    │  │    (8083)    │
└──────────────┘  └──────────────┘  └──────────────┘
        │                  │                  │
        │         ┌───────▼───────┐          │
        │         │Recommendation │          │
        │         │ Service (8084)│          │
        │         └───────────────┘          │
        └──────────────────┬─────────────────┘
                           │
┌──────────────────────────▼─────────────────────────────┐
│                 Infrastructure Layer                    │
│  PostgreSQL (5432)  •  Redis (6379)  •  RabbitMQ (5672)│
└─────────────────────────────────────────────────────────┘
```

---

## 📁 Project Structure

```
POC_Dating/
├── backend/
│   ├── pom.xml                     # Parent POM (dependency management)
│   ├── common-library/             # Shared code (events, DTOs, exceptions)
│   ├── api-gateway/                # Entry point, routing, JWT validation
│   ├── user-service/               # Auth, profiles, preferences
│   ├── match-service/              # Swipes, matching logic
│   ├── chat-service/               # Real-time messaging, WebSocket
│   ├── recommendation-service/     # ML scoring algorithm
│   └── vaadin-ui-service/          # Web UI (Pure Java)
├── db/
│   ├── init/                       # Initial schema (runs on startup)
│   └── migrations/                 # Flyway versioned migrations
├── docs/                           # Architecture & design documents
└── docker-compose.yml              # Local development orchestration
```

---

## 🔧 Services Deep Dive

### 1. API Gateway (`api-gateway` - Port 8080)

**Purpose:** Single entry point for all API requests.

**Key Files:**

| File                           | Purpose                                    |
|:-------------------------------|:-------------------------------------------|
| `GatewayRoutesConfig.java`     | Routes requests to backend services        |
| `JwtAuthenticationFilter.java` | Validates JWT tokens on protected routes   |
| `RateLimitFilter.java`         | Limits API requests per user               |
| `LoggingFilter.java`           | Request/response logging                   |

**Route Mappings:**
```
/api/users/**         → user-service:8081
/api/matches/**       → match-service:8082
/api/chat/**          → chat-service:8083
/api/recommendations/**→ recommendation-service:8084
```

---

### 2. User Service (`user-service` - Port 8081)

**Purpose:** User authentication, profiles, and preferences.

**Key Components:**

| Layer           | Files                                                              | Purpose         |
|:----------------|:-------------------------------------------------------------------|:----------------|
| **Controllers** | `AuthController`, `UserController`, `PreferenceController`         | REST endpoints  |
| **Services**    | `AuthService`, `UserService`, `PreferenceService`, `TokenService`  | Business logic  |
| **Models**      | `User`, `UserPreference`, `RefreshToken`, `AuditLog`               | JPA entities    |
| **Security**    | `JwtTokenProvider`, `JwtAuthenticationFilter`                      | JWT handling    |

**Data Flow - Registration:**
```
1. POST /api/users/register → AuthController.register()
2. AuthService validates + hashes password (BCrypt)
3. User saved to PostgreSQL
4. JWT tokens generated (access + refresh)
5. UserRegisteredEvent → RabbitMQ
6. Other services receive event and update caches
```

**Key Features:**
- BCrypt password hashing with validation
- JWT with refresh token rotation
- User preferences (age range, distance, interests)
- Event publishing on registration/update/delete

---

### 3. Match Service (`match-service` - Port 8082)

**Purpose:** Handles swipes and creates matches when mutual.

**Key Components:**

| Layer           | Files                                                       | Purpose              |
|:----------------|:------------------------------------------------------------|:---------------------|
| **Controllers** | `SwipeController`, `MatchController`, `FeedController`      | REST endpoints       |
| **Services**    | `SwipeService`, `MatchService`, `FeedService`               | Business logic       |
| **Models**      | `Swipe`, `Match`, `MatchScore`                              | JPA entities         |
| **Events**      | `MatchEventPublisher`, `UserEventListener`                  | RabbitMQ integration |

**Swipe Flow:**
```
1. POST /api/matches/swipe → SwipeController.swipe()
2. SwipeService validates (no self-swipe, no duplicate)
3. Swipe saved to database
4. If LIKE/SUPER_LIKE: check for mutual swipe
5. If mutual → Create Match + MatchScore
6. MatchCreatedEvent → RabbitMQ → Chat Service creates conversation
7. Return SwipeResponse (with matchId if matched)
```

**Swipe Types:**
- `LIKE` - Standard positive swipe (can create match)
- `PASS` - Negative swipe (no match possible)
- `SUPER_LIKE` - Premium positive swipe (can create match)

---

### 4. Chat Service (`chat-service` - Port 8083)

**Purpose:** Real-time messaging between matched users.

**Key Components:**

| Layer           | Files                                                                          | Purpose      |
|:----------------|:-------------------------------------------------------------------------------|:-------------|
| **Controllers** | `ChatWebSocketController`, `ChatRestController`, `ConversationController`      | Endpoints    |
| **Services**    | `ChatService`, `ChatMessageService`, `PresenceService`, `RateLimitService`     | Logic        |
| **Models**      | `Message`, `Conversation`, `FileAttachment`                                    | JPA entities |
| **WebSocket**   | `WebSocketConfig`, `WebSocketAuthInterceptor`, `WebSocketEventListener`        | Real-time    |

**Messaging Flow:**
```
1. User connects via WebSocket (STOMP protocol)
2. WebSocketAuthInterceptor validates JWT
3. User sends message to /app/chat.send
4. ChatWebSocketController processes message
5. Message saved to PostgreSQL
6. Message broadcast to recipient via /topic/chat/{matchId}
7. PresenceService tracks online status
8. MessageSentEvent → RabbitMQ (for notifications)
```

**Message States:**
- `SENT` - Message created
- `DELIVERED` - Received by client
- `READ` - Viewed by recipient

**WebSocket Events:**

| Event             | Purpose             |
|:------------------|:--------------------|
| `ChatMessage`     | New message sent    |
| `TypingIndicator` | User is typing      |
| `PresenceChange`  | User online/offline |
| `MessagesRead`    | Read receipts       |

---

### 5. Recommendation Service (`recommendation-service` - Port 8084)

**Purpose:** ML-based user recommendations using a multi-factor scoring algorithm.

**Key Components:**

| Layer           | Files                                                                                               | Purpose            |
|:----------------|:----------------------------------------------------------------------------------------------------|:-------------------|
| **Controllers** | `RecommendationController`                                                                          | REST endpoints     |
| **Services**    | `RecommendationService`, `ScoringService`, `PreferenceAnalyzerService`, `ScoreAggregator`           | Logic              |
| **Scorers**     | `ActivityScorer`, `AgeCompatibilityScorer`, `GenderPreferenceScorer`, `InterestScorer`, `LocationScorer` | Individual factors |
| **Models**      | `Recommendation`, `InteractionHistory`, `User`                                                      | JPA entities       |

**Scoring Algorithm:**
```
Total Score = Σ (Weight × FactorScore)

Factors:
├── Profile Completeness (photos, bio, verification)
├── Preference Match (age, gender, distance)
├── Interest Overlap (shared hobbies/interests)
├── Activity Level (recent logins, engagement)
├── Location Proximity (distance in km)
└── ML Prediction (historical swipe patterns)
```

**Recommendation Flow:**
```
1. GET /api/recommendations → RecommendationController
2. Check for cached recommendations
3. If stale: regenerate via generateRecommendations()
4. Get eligible candidates from User Service
5. Score each candidate using ScoringService
6. Sort by score, limit results
7. Cache recommendations with 24hr TTL
8. Return RecommendationListResponse
```

---

### 6. Vaadin UI Service (`vaadin-ui-service` - Port 8090)

**Purpose:** Pure Java web interface using Vaadin Flow.

**Key Views:**

| View                 | Purpose                  |
|:---------------------|:-------------------------|
| `LoginView`          | Authentication entry     |
| `RegisterView`       | New user signup          |
| `SwipeView`          | Main swiping interface   |
| `MatchesView`        | List of matches          |
| `ChatView`           | Messaging interface      |
| `MessagesView`       | Conversation list        |
| `ProfileView`        | User profile             |
| `PreferencesView`    | Match preferences        |
| `SettingsView`       | Account settings         |
| `AdminDashboardView` | Admin panel              |

**Feign Clients:**
```java
UserServiceClient           → user-service:8081
MatchServiceClient          → match-service:8082
ChatServiceClient           → chat-service:8083
RecommendationServiceClient → recommendation-service:8084
```

**Components:**

| Component                | Purpose                   |
|:-------------------------|:--------------------------|
| `ProfileCard`            | User profile display      |
| `OnlineStatusBadge`      | Presence indicator        |
| `VerificationBadge`      | Verified user indicator   |
| `InterestTagsComponent`  | Interest chips            |
| `ImageUploadComponent`   | Photo management          |

---

### 7. Common Library (`common-library`)

**Purpose:** Shared code across all microservices.

**Contents:**

| Package      | Purpose                                                                      |
|:-------------|:-----------------------------------------------------------------------------|
| `constant/`  | Enums: `Gender`, `MatchStatus`, `MessageStatus`, `SwipeType`, `UserStatus`   |
| `dto/`       | Shared DTOs: `ErrorResponse`, `PageResponse`                                 |
| `event/`     | Event classes: `UserRegisteredEvent`, `MatchCreatedEvent`, `MessageSentEvent`|
| `exception/` | Shared exceptions: `UserNotFoundException`, `UnauthorizedException`          |
| `config/`    | `RabbitMQConstants`, `CacheConstants`                                        |
| `util/`      | `DateTimeUtil` helpers                                                       |

---

## 🗄️ Database Schema

### Core Tables

| Table              | Purpose              | Key Columns                                              |
|:-------------------|:---------------------|:---------------------------------------------------------|
| `users`            | User profiles        | id, email, username, password_hash, gender, bio, location|
| `user_preferences` | Match preferences    | user_id, min_age, max_age, max_distance_km, interested_in|
| `photos`           | User photos          | user_id, url, display_order, is_primary                  |
| `swipes`           | Swipe actions        | user_id, target_user_id, action (LIKE/PASS/SUPER_LIKE)   |
| `matches`          | Mutual matches       | user1_id, user2_id, matched_at, ended_at                 |
| `match_scores`     | Compatibility scores | match_id, score, factors (JSONB)                         |
| `messages`         | Chat messages        | match_id, sender_id, content, status (SENT/DELIVERED/READ)|
| `recommendations`  | Pre-computed recs    | user_id, target_user_id, score, factors                  |

### Supporting Tables

| Table                | Purpose                    |
|:---------------------|:---------------------------|
| `refresh_tokens`     | JWT token management       |
| `user_blocks`        | Block functionality        |
| `notifications`      | Push/in-app notifications  |
| `verification_codes` | Email/phone verification   |
| `interaction_history`| Analytics/behavior         |
| `reports`            | User moderation            |
| `audit_logs`         | System audit trail         |

### Key Constraints

```sql
-- Prevent self-actions
CONSTRAINT no_self_swipe CHECK (user_id != target_user_id)
CONSTRAINT no_self_match CHECK (user1_id != user2_id)

-- Enforce order for unique pairs
CONSTRAINT user1_before_user2 CHECK (user1_id < user2_id)

-- Data integrity triggers
validate_message_sender()     -- Sender must be part of match
enforce_match_state_consistency() -- ended_at set when UNMATCHED
```

---

## 📨 Event-Driven Architecture

### Exchanges & Queues

```
user.exchange
├── user.registered.queue      → match-service, recommendation-service
├── user.updated.queue         → match-service, recommendation-service
└── user.deleted.queue         → all services

match.exchange
├── match.created.queue        → chat-service (creates conversation)
└── match.ended.queue          → chat-service (closes conversation)

chat.exchange
├── message.sent.queue         → notification-service
└── message.read.queue         → analytics

notification.exchange
└── (push notifications)
```

### Event Flow Example: New Match

```
1. User A swipes LIKE on User B
2. SwipeService detects mutual like
3. Match created in database
4. MatchEventPublisher.publishMatchCreated()
5. RabbitMQ → match.created.queue
6. ChatService MatchEventListener receives event
7. Conversation created automatically
8. Both users notified in real-time
```

---

## 🔐 Security

### Authentication Flow

```
1. User submits credentials → AuthController.login()
2. AuthService validates password (BCrypt)
3. JwtTokenProvider generates:
   - Access Token (15 min TTL)
   - Refresh Token (7 day TTL, stored in DB)
4. Tokens returned to client
5. Client includes Authorization: Bearer <token>
6. API Gateway validates JWT on each request
7. User ID extracted and passed via X-User-Id header
```

### Security Layers

| Layer            | Implementation                     |
|:-----------------|:-----------------------------------|
| Password         | BCrypt with strength validation    |
| Transport        | HTTPS (TLS 1.3)                    |
| Token            | JWT with HS256 signing             |
| Rate Limiting    | Redis-backed sliding window        |
| Input Validation | `@Valid` annotations               |
| CORS             | Configured in each service         |

---

## ⚡ Caching Strategy

### Redis Cache Keys

| Cache                 | Purpose              | TTL           |
|:----------------------|:---------------------|:--------------|
| `recommendations`     | User recommendations | 24h           |
| `compatibility-scores`| Score between users  | 1h            |
| `feed`                | Swipe candidates     | 5m            |
| `user-profiles`       | Profile data         | 10m           |
| `sessions`            | User sessions        | Session-based |
| `presence`            | Online status        | Real-time     |

### Cache Invalidation

```java
@CacheEvict(value = "feed", key = "#userId")
public SwipeResponse recordSwipe(UUID userId, SwipeRequest request) {
    // After swipe, clear feed cache so swiped user is excluded
}
```

---

## 🚀 Running the Application

### Prerequisites
- Java 21+
- Maven 3.8+
- Docker & Docker Compose

### Quick Start

```bash
# 1. Clone and configure
cd POC_Dating
cp .env.example .env

# 2. Start infrastructure
docker-compose up -d postgres redis rabbitmq

# 3. Build all services
cd backend && mvn clean install

# 4. Start services (in separate terminals)
cd user-service && mvn spring-boot:run
cd match-service && mvn spring-boot:run
cd chat-service && mvn spring-boot:run
cd recommendation-service && mvn spring-boot:run
cd api-gateway && mvn spring-boot:run
cd vaadin-ui-service && mvn spring-boot:run

# 5. Access application
open http://localhost:8090
```

### Docker Compose (Full Stack)

```bash
docker-compose up -d
# All services start automatically
# UI available at http://localhost:8090
```

---

## 📊 Service Ports Reference

| Service        | Port       | Purpose              |
|:---------------|:-----------|:---------------------|
| PostgreSQL     | 5432       | Primary database     |
| Redis          | 6379       | Cache & sessions     |
| RabbitMQ       | 5672/15672 | Message broker / UI  |
| API Gateway    | 8080       | Public API entry     |
| User Service   | 8081       | Auth & profiles      |
| Match Service  | 8082       | Swipes & matches     |
| Chat Service   | 8083       | Real-time chat       |
| Recommendation | 8084       | ML scoring           |
| Vaadin UI      | 8090       | Web interface        |

---

## 📚 Key Documentation

| Document     | Path                            | Purpose          |
|:-------------|:--------------------------------|:-----------------|
| README       | `README.md`                     | Project overview |
| Architecture | `docs/ARCHITECTURE.md`          | System design    |
| API Spec     | `docs/API-SPECIFICATION.md`     | REST contracts   |
| Database     | `docs/DATABASE-SCHEMA.md`       | Schema details   |
| Development  | `docs/DEVELOPMENT.md`           | Dev guide        |
| Vaadin       | `docs/VAADIN_IMPLEMENTATION.md` | UI framework     |

---

## 🔄 Data Flow Summary

### Swipe → Match → Chat Flow

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   User A    │     │   User B    │     │   System    │
└──────┬──────┘     └──────┬──────┘     └──────┬──────┘
       │                   │                   │
       │ LIKE on B         │                   │
       │──────────────────►│                   │
       │                   │ (stored)          │
       │                   │                   │
       │                   │ LIKE on A         │
       │◄──────────────────│                   │
       │                   │                   │
       │         ┌─────────▼─────────┐        │
       │         │  MATCH CREATED!   │        │
       │         └─────────┬─────────┘        │
       │                   │                   │
       │        Event: match.created          │
       │                   │──────────────────►│
       │                   │                   │
       │                   │   Conversation    │
       │                   │    Created        │
       │◄──────────────────┼───────────────────│
       │                   │                   │
       │      "You matched with B!"           │
       │◄────────────────────────────────────  │
       │                   │                   │
       │   Hello! 👋       │                   │
       │──────────────────►│                   │
       │                   │                   │
       │                   │ WebSocket push    │
       │                   │◄──────────────────│
       │                   │                   │
       │                   │ "A: Hello! 👋"    │
       │                   │                   │
```

---

## ✅ Summary

This POC Dating Application demonstrates:

1. **Microservices Architecture** - 7 independent, deployable services
2. **Event-Driven Communication** - RabbitMQ for async messaging
3. **Real-Time Features** - WebSocket for instant messaging
4. **Caching Strategy** - Redis for performance
5. **Security Best Practices** - JWT, BCrypt, rate limiting
6. **Database Design** - PostgreSQL with proper constraints and indexes
7. **Pure Java Stack** - Vaadin UI eliminates JavaScript complexity
8. **Docker Ready** - Full containerization for easy deployment

The architecture is designed to scale horizontally with each service independently deployable and cacheable.
