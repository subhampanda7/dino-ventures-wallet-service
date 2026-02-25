# Internal Wallet Service

A high-performance wallet service for managing virtual credits in gaming/loyalty platforms.

## Technology Stack

- **Backend**: Spring Boot 3.2 with Java 17
- **Database**: PostgreSQL 15
- **Migration**: Flyway
- **Containerization**: Docker & Docker Compose

### Why Spring Boot?

- Mature ecosystem with excellent database transaction support
- Built-in connection pooling (HikariCP)
- JPA/Hibernate for ORM with pessimistic locking support
- Easy integration with Flyway for database migrations

## Quick Start

### Using Docker (Recommended)

```bash
chmod +x setup.sh
./setup.sh
```

Or manually:

```bash
docker-compose up --build
```

### Manual Setup

1. Install PostgreSQL and create database:
```bash
psql -U postgres -f seed.sql
```

2. Update `src/main/resources/application.yml` with your database credentials

3. Build and run:
```bash
./mvnw spring-boot:run
```

## API Endpoints

### Top Up (Purchase Credits)
```bash
curl -X POST http://localhost:8080/api/v1/wallet/topup \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "USR-001",
    "assetCode": "GOLD_COINS",
    "amount": 500,
    "idempotencyKey": "topup-001"
  }'
```

### Issue Bonus
```bash
curl -X POST http://localhost:8080/api/v1/wallet/bonus \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "USR-001",
    "assetCode": "GOLD_COINS",
    "amount": 100,
    "reason": "Referral bonus",
    "idempotencyKey": "bonus-001"
  }'
```

### Spend Credits
```bash
curl -X POST http://localhost:8080/api/v1/wallet/spend \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "USR-001",
    "assetCode": "GOLD_COINS",
    "amount": 50,
    "description": "In-game item purchase",
    "idempotencyKey": "spend-001"
  }'
```

### Get Balance
```bash
curl http://localhost:8080/api/v1/wallet/balance/USR-001
```

### Get Ledger
```bash
curl http://localhost:8080/api/v1/wallet/ledger/USR-001
```

## Pre-seeded Data

### Asset Types
| Code | Name |
|------|------|
| GOLD_COINS | Gold Coins |
| DIAMONDS | Diamonds |
| LOYALTY_POINTS | Loyalty Points |

### Accounts
| Account Number | Type | Name | Initial Balance (per asset) |
|----------------|------|------|----------------------------|
| SYS-TREASURY-001 | SYSTEM | Treasury | 1M/500K/2M |
| SYS-REVENUE-001 | SYSTEM | Revenue | 0 |
| USR-001 | USER | Alice Johnson | 1000/50/500 |
| USR-002 | USER | Bob Smith | 2000/100/1000 |

## Concurrency Strategy

### Pessimistic Locking with Ordered Acquisition

The service uses `SELECT ... FOR UPDATE` with **consistent lock ordering** to prevent deadlocks:

1. When transferring between two wallets, both wallet IDs are collected
2. Wallets are locked in ascending ID order (lower ID first)
3. This ensures all concurrent transactions acquire locks in the same order
4. Database-level CHECK constraint prevents negative balances

### Idempotency

Every transaction requires an `idempotencyKey`:

- Duplicate requests return the cached response
- Prevents double-spending from network retries
- Keys are stored with full response for replay

## Architecture

### Double-Entry Ledger

Every transaction creates paired ledger entries:

- **DEBIT** entry on source wallet
- **CREDIT** entry on destination wallet

This ensures:
- Complete audit trail
- Balance reconciliation capability
- Transaction traceability

### Transaction Flow

```
Top-up:     Treasury (DEBIT) → User Wallet (CREDIT)
Bonus:      Treasury (DEBIT) → User Wallet (CREDIT)  
Spend:      User Wallet (DEBIT) → Revenue (CREDIT)
```

## Project Structure

```
wallet-service/
├── src/main/java/com/dino/wallet/
│   ├── config/          # Configuration classes
│   ├── controller/      # REST controllers
│   ├── dto/             # Request/Response DTOs
│   ├── entity/          # JPA entities
│   ├── exception/       # Exception handlers
│   ├── repository/      # Data repositories
│   └── service/         # Business logic
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/    # Flyway migrations
├── docker-compose.yml
├── Dockerfile
├── seed.sql
└── setup.sh
```
