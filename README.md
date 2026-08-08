# Payflow

Payment registration microservice: create a payment, read or update its status, and publish to RabbitMQ when the status actually changes.

**Stack:** Java 21 · Spring Boot · MySQL · RabbitMQ · Lombok · JUnit · Docker · Swagger

---

## What it does

1. Create a payment (concept, quantity, payer, payee, amount, status)
2. Read the payment status by id
3. Update the payment status by id
4. Notify RabbitMQ **only** when the status value changes

## Architecture

### Request path

How a call moves through the service: HTTP → business logic → MySQL, with RabbitMQ only on a real status change.

```mermaid
flowchart LR
    Client([Client]) --> API[REST API]
    API --> Service[PaymentService]
    Service --> DB[(MySQL)]
    Service -->|status changed| MQ[[RabbitMQ]]
```

### Status update sequence

What happens on `PATCH .../status`: load the payment, and publish to RabbitMQ only when the new status differs from the current one.

```mermaid
sequenceDiagram
    actor Client
    participant API as PaymentController
    participant Svc as PaymentService
    participant DB as MySQL
    participant MQ as RabbitMQ

    Client->>API: PATCH /payments/{id}/status
    API->>Svc: updateStatus
    Svc->>DB: load payment
    alt status changed
        Svc->>DB: save
        Svc->>MQ: publish PaymentStatusChangedEvent
    else same status
        Svc-->>API: return as-is (no publish)
    end
    API-->>Client: 200 PaymentResponse
```

### Application layers

How the code is split: the controller stays thin, the service owns the rules, and messaging goes through a notifier abstraction.

```mermaid
flowchart TB
    Client([Client]) --> Controller[controller]
    Controller --> Model[model - request / response]
    Controller --> Service[service - PaymentService]
    Service --> Domain[domain - Payment]
    Service --> Repo[repository]
    Repo --> DB[(MySQL)]
    Service --> Notifier[PaymentStatusNotifier]
    Notifier --> MQ[[RabbitMQ]]
```

---

## API

**Base URL:** `http://localhost:8080`

| Method | Path | Purpose |
|--------|------|---------|
| `POST` | `/api/payments` | Register a payment |
| `GET` | `/api/payments/{id}/status` | Read status |
| `PATCH` | `/api/payments/{id}/status` | Change status |

**Statuses:** `PENDING` · `COMPLETED` · `FAILED`

Same status again → no-op (no DB write for a change, no RabbitMQ message).

Fresh MySQL volume → `sql/init.sql` seeds payments `id` 1 and 2 so get-status works immediately.

### Try it

```bash
# Create
curl -s -X POST http://localhost:8080/api/payments \
  -H 'Content-Type: application/json' \
  -d '{
    "concept": "Consulting services",
    "quantity": 1,
    "payer": "Alice",
    "payee": "Bob",
    "amount": 1500.00,
    "status": "PENDING"
  }'

# Get status
curl -s http://localhost:8080/api/payments/1/status

# Update status (publishes to RabbitMQ)
curl -s -X PATCH http://localhost:8080/api/payments/1/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"COMPLETED"}'
```

### Related URLs

| What | Where |
|------|-------|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/api-docs |
| Postman | `postman/payflow.postman_collection.json` |
| RabbitMQ UI | http://localhost:15672 (`guest` / `guest`) |
| MySQL | `localhost:3306` · user / pass / db = `payflow` |

**RabbitMQ publish target** (defined in `RabbitConfig`):

| Piece | Name |
|-------|------|
| Exchange | `payment.status` (direct) |
| Routing key | `payment.status.changed` |
| Queue | `payment.status.changed.q` |

---

## How to run

**Need:** Docker Desktop. Also Java 21 if you run the app from IntelliJ.

From your Mac (browser, Postman, curl) use `localhost`.  
Inside Docker, the app reaches MySQL / RabbitMQ by service name (`mysql`, `rabbitmq`).

### 1 — IntelliJ app + Docker MySQL & RabbitMQ

```bash
docker compose up -d mysql rabbitmq
docker compose ps   # wait until both are healthy
```

Run `PayflowApplication` in IntelliJ (or `./mvnw spring-boot:run`).

> Do not start the `payflow` container — port `8080` would conflict with IntelliJ.  
> `Connection refused` → MySQL or RabbitMQ is not up yet.

### 2 — Everything in Docker

```bash
docker compose up --build
```

Builds the app from the `Dockerfile` and starts MySQL, RabbitMQ, and Payflow. Use the [API](#api) URLs above.

### 3 — Stop, restart, or reset the database

```bash
# Stop (keeps DB data)
docker compose down

# Start again
docker compose up -d mysql rabbitmq   # IntelliJ mode
# or
docker compose up --build             # full stack

# Wipe DB and re-run sql/init.sql
docker compose down -v
docker compose up -d mysql rabbitmq   # or: docker compose up --build
```

`-v` deletes volumes. Without it, `init.sql` does **not** run again.

---

## Project layout

```text
payflow/
├── sql/init.sql                 MySQL schema + seed data
├── Dockerfile                   Multi-stage Java 21 build
├── docker-compose.yml           MySQL + RabbitMQ + app
├── postman/                     API collection
└── src/main/java/com/marioher/payflow/
    ├── PayflowApplication.java
    ├── config/                  RabbitMQ exchange, queue, binding
    ├── controller/              REST endpoints
    ├── model/                   Request / response records
    ├── domain/                  Payment entity + PaymentStatus
    ├── event/                   Status-changed message payload
    ├── repository/              JpaRepository
    └── service/                 Business rules + Rabbit notifier
```

| Layer | Responsibility |
|-------|----------------|
| `controller` | HTTP mapping only |
| `model` | Request/response DTOs |
| `service` | Create / get / update; notify on real status change |
| `domain` | Payment state (`changeStatus`) |
| `repository` | MySQL via Spring Data JPA |
| `config` | RabbitMQ topology |

Schema lives in `sql/init.sql`. Hibernate uses `ddl-auto: validate`.

---

## Tests

```bash
./mvnw test
```

Covers `PaymentService` with a mocked repository and notifier.
