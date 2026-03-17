# Demat Account Microservice

Spring Boot microservice for creating and managing Demat (dematerialisation) accounts, backed by MongoDB, secured with JWT via Spring Security, cached in a Redis cluster, and publishing domain events to a RabbitMQ cluster — all fronted by a Kong API Gateway cluster.

---

## Architecture Overview

```
Client
  │  HTTPS
  ▼
Kong API Gateway Cluster (3 nodes)
  │  JWT validation · rate limiting · routing
  ▼
Spring Boot Microservice (port 8080)
  ├── Spring Security + JWT Filter
  ├── REST Controllers  →  Service Layer  →  MongoDB Replica Set
  ├── Redis Cluster     ←  JWT blacklist / session / account cache
  └── RabbitMQ Cluster  ←  account.created / updated / deleted events
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.2, Java 17 |
| Security | Spring Security 6, JJWT 0.12 |
| Database | MongoDB 7 (Replica Set) |
| Cache | Redis 7.2 (Cluster — 3 masters + 3 replicas) |
| Messaging | RabbitMQ 3.12 (3-node cluster, Topic Exchange) |
| Gateway | Kong 3.5 (declarative, DB-less, JWT plugin) |
| Build | Maven 3.9 |
| Container | Docker Compose |

---

## Quick Start

```bash
# 1. Clone and build
git clone <repo-url>
cd demat-account-service

# 2. Start all infrastructure + service
docker-compose up -d

# 3. Wait ~20 seconds for clusters to initialise, then verify
curl http://localhost:8000/api/v1/actuator/health
```

---

## API Reference

All endpoints are prefixed `/api/v1` and routed through Kong on port `8000`.

### Auth

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/auth/login` | Public | Login, returns JWT pair |
| POST | `/auth/refresh` | Public | Refresh access token |
| POST | `/auth/logout` | Bearer | Blacklist token, clear refresh |

**Login request:**
```json
{
  "username": "admin",
  "password": "password"
}
```

**Login response:**
```json
{
  "success": true,
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "accessTokenExpiresIn": 900000,
    "tokenType": "Bearer"
  }
}
```

---

### Demat Accounts

All demat endpoints require `Authorization: Bearer <token>` header.

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/demat/accounts` | USER, ADMIN | Create new demat account |
| GET | `/demat/accounts` | ADMIN | List all accounts (paginated) |
| GET | `/demat/accounts/{accId}` | USER, ADMIN, READONLY | Get by account ID |
| GET | `/demat/accounts/pan/{panNumber}` | USER, ADMIN | Get by PAN |
| GET | `/demat/accounts/customer/{custId}` | USER, ADMIN | List by customer |
| PUT | `/demat/accounts/{accId}` | USER, ADMIN | Full update |
| PATCH | `/demat/accounts/{accId}` | USER, ADMIN | Partial update |
| DELETE | `/demat/accounts/{accId}` | ADMIN only | Soft delete (→ CLOSED) |

**Create account request:**
```json
{
  "custId": "CUST123456",
  "panNumber": "ABCDE1234F",
  "mobileNumber": "9876543210",
  "email": "investor@example.com",
  "accountType": "INDIVIDUAL",
  "dpId": "DP12345",
  "address": {
    "line1": "101 Dalal Street",
    "line2": "Fort",
    "city": "Mumbai",
    "state": "Maharashtra",
    "country": "India",
    "pinCode": "400001",
    "addressType": "PERMANENT"
  },
  "nomineeDetails": {
    "name": "Jane Doe",
    "relationship": "SPOUSE",
    "dateOfBirth": "1990-05-15",
    "pan": "XYZDE5678G"
  },
  "bankDetails": {
    "accountNumber": "012345678901",
    "ifscCode": "HDFC0001234",
    "bankName": "HDFC Bank",
    "branchName": "Fort Branch",
    "accountType": "SAVINGS"
  }
}
```

---

## DematAccount Fields

| Field | Type | Validation | Description |
|---|---|---|---|
| accId | String | Auto-generated | Unique account ID (DEMAT + 12 chars) |
| custId | String | Required | Customer reference ID |
| panNumber | String | PAN format, unique | Permanent Account Number |
| mobileNumber | String | Indian mobile format | 10-digit mobile |
| email | String | Valid email | Email address |
| address | Object | Required | Permanent/correspondence address |
| nomineeDetails | Object | Optional | Nominee info |
| bankDetails | Object | Optional | Linked bank account |
| accountType | Enum | Required | INDIVIDUAL / CORPORATE / NRI / HUF |
| kycStatus | Enum | System-set | PENDING / VERIFIED / REJECTED / EXPIRED |
| status | Enum | System-set | ACTIVE / INACTIVE / SUSPENDED / CLOSED / PENDING |
| dpId | String | Optional | Depository Participant ID |
| boId | String | Auto | Beneficial Owner ID |
| cdslRegistered | boolean | System | CDSL registration flag |
| nsdlRegistered | boolean | System | NSDL registration flag |

---

## JWT Security Flow

```
1. POST /auth/login  →  credentials verified  →  AccessToken (15 min) + RefreshToken (7 days)
2. Every request     →  Kong JWT plugin validates signature + expiry
3. JwtAuthFilter     →  validates token, checks Redis blacklist, sets SecurityContext
4. POST /auth/logout →  access token added to Redis blacklist (TTL = remaining expiry)
                        refresh token deleted from Redis
5. POST /auth/refresh→  new token pair issued, old refresh token invalidated
```

---

## RabbitMQ Events

Exchange: `demat.account.exchange` (TopicExchange, durable)

| Event | Routing Key | Queue | Trigger |
|---|---|---|---|
| AccountCreatedEvent | `account.created` | `demat.account.created` | New account saved |
| AccountUpdatedEvent | `account.updated` | `demat.account.updated` | Account modified |
| AccountDeletedEvent | `account.deleted` | `demat.account.deleted` | Account closed |

All queues have a dead-letter exchange (`demat.account.exchange.dlx`) configured. Consumer uses manual ACK with retry (max 3 attempts).

---

## Redis Key Schema

| Key Pattern | TTL | Usage |
|---|---|---|
| `jwt:blacklist:<token>` | Remaining token TTL | Logout blacklist |
| `refresh:<username>` | 7 days | Refresh token storage |
| `accounts::<accId>` | 10 min | Account response cache |
| `customer-accounts::<custId>` | 5 min | Customer account list cache |

---

## Running Tests

```bash
# Unit + integration tests
mvn test

# With coverage report
mvn verify jacoco:report
```
