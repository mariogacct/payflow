# Prompt: payment microservice (Spring Boot)

Use the following instructions to implement the exercise in [`ejercicio.md`](ejercicio.md) from scratch. Follow the sections in order. Do not invent features beyond the exercise and the deliverables listed there.

---

## 1. Goal

Build a small Spring Boot microservice that:

1. Registers a payment with: concept, quantity, payer, payee, amount, status  
2. Returns the payment status by id  
3. Updates the payment status by id  
4. Publishes to RabbitMQ **only when the status value actually changes**

Map the Spanish terms from `ejercicio.md` to **English** in code, JSON, SQL, comments, and README:

| Exercise | English |
|---|---|
| concepto | `concept` |
| cantidad | `quantity` |
| quién realiza el pago | `payer` |
| a quién se le paga | `payee` |
| monto | `amount` |
| estatus | `status` |

Status values: `PENDING`, `COMPLETED`, `FAILED`.

---

## 2. Constraints

**Required tools:** Java 21+, Spring Boot, MySQL, RabbitMQ, JUnit, Docker, Swagger.

**Required deliverables:** Java source, `.sql` file(s), `Dockerfile`, `docker-compose.yml`, Postman collection, git-ready repo. Keep this `PROMPT.md` and `ejercicio.md` for the exercise note about attaching prompts/workflow.

**Style:**

- Minimum elegant number of classes and lines  
- SOLID where it reduces coupling (especially messaging behind an interface)  
- Use **records** for request/response DTOs and the status-changed event  
- Use Lombok `@Builder` on the JPA entity (`Payment`) for construction  

- Short class-level Javadoc (1–2 lines) on every type  
- Short section comments in `pom.xml`, `application.yml`, `Dockerfile`, `docker-compose.yml`, `sql/init.sql`  
- Human-readable README focused on the product and how to run it  

**Do not add:** Flyway, Liquibase, H2, Actuator, Security, Validation starter as a feature, Testcontainers, Docker Compose Spring support, outbox, soft deletes, pagination, service interface+impl when there is only one impl, or extra endpoints/fields.

---

## 3. Project identity

| Item | Value |
|---|---|
| Artifact / folder | `payflow` |
| GroupId | `com.marioher` |
| Package | `com.marioher.payflow` |
| Main class | `PayflowApplication` |

---

## 4. Bootstrap

Generate a Maven project (Spring Initializr or equivalent):

- Java 21, Spring Boot current stable GA, jar  
- Dependencies: Web/WebMVC, Data JPA, MySQL driver, AMQP  

Then:

- Add `springdoc-openapi-starter-webmvc-ui` (Boot-compatible version) for Swagger  
- Add `lombok` (optional) and exclude it from the Spring Boot fat jar  
- Add `spring-boot-starter-test` (test scope)  
- Remove empty Initializr placeholders (`url`, `licenses`, `developers`, `scm`) and unused specialized test starters  
- Comment `pom.xml` by section  

---

## 5. Package layout

```text
com.marioher.payflow/
├── PayflowApplication.java
├── config/          RabbitMQ topology + JSON converter
├── controller/      PaymentController
├── model/           Request/response records
├── domain/          Payment entity + PaymentStatus enum
├── event/           PaymentStatusChangedEvent
├── repository/      PaymentRepository (JpaRepository)
└── service/         PaymentService + PaymentStatusNotifier + RabbitPaymentStatusNotifier
```

Repo root also needs: `sql/init.sql`, `Dockerfile`, `docker-compose.yml`, `.dockerignore`, `postman/payflow.postman_collection.json`, `README.md`.

---

## 6. Domain and SQL

**PaymentStatus** enum: `PENDING`, `COMPLETED`, `FAILED`.

**Payment** entity:

- Fields: id, concept, quantity, payer, payee, amount, status  
- Lombok `@Getter @Builder` with `protected` no-arg ctor (JPA) and private all-args ctor  
- Create via `Payment.builder()...build()` (no `new Payment(...)`)  
- `Optional<PaymentStatus> changeStatus(PaymentStatus newStatus)` — empty if unchanged, otherwise previous status  

**PaymentRepository:** `extends JpaRepository<Payment, Long>` — no custom queries.

**sql/init.sql:**

- `CREATE TABLE payment` matching the entity  
- Seed two rows (ids 1 and 2) so GET status works immediately  
- Comment when it runs, status values, and why seeds exist  
- Mounted in Compose to MySQL `/docker-entrypoint-initdb.d/`  

**JPA:** `ddl-auto: validate`, `open-in-view: false`. Schema owned by SQL, not Hibernate.

---

## 7. Messaging

**PaymentStatusChangedEvent** record: paymentId, previousStatus, newStatus, occurredAt.

**PaymentStatusNotifier** interface: `void notify(PaymentStatusChangedEvent event)`.

**RabbitPaymentStatusNotifier:** implements notifier via `RabbitTemplate.convertAndSend`.

**RabbitConfig:** constants + beans for:

- Exchange `payment.status` (direct)  
- Queue `payment.status.changed.q`  
- Routing key `payment.status.changed`  
- Binding + `JacksonJsonMessageConverter`  

Service depends on the **interface**, not on `RabbitTemplate`.

---

## 8. Service rules

`PaymentService`:

1. `create` — map request → entity → save  
2. `getStatus` — find by id or 404  
3. `updateStatus` — find by id or 404; `changeStatus`; only if changed → save + notify  

Use `ResponseStatusException(NOT_FOUND, ...)` for missing payments.  
Same status → return as-is, no notify, no unnecessary save.  
`@Transactional` on writes; read-only on get.

---

## 9. REST API

Base path: `/api/payments`

| Method | Path | Response |
|---|---|---|
| `POST` | `/api/payments` | `201` + full payment |
| `GET` | `/api/payments/{id}/status` | `{ id, status }` |
| `PATCH` | `/api/payments/{id}/status` | full payment |

DTO **records** in `model`: `CreatePaymentRequest`, `UpdateStatusRequest`, `PaymentResponse`, `PaymentStatusResponse`.  
Controller lives in `controller`. Use `PaymentResponse.from(payment)` to map entity → response.  
Swagger annotations on the controller. UI at `/swagger-ui.html`, docs at `/api-docs`.

---

## 10. application.yml

Comment each section. Env overrides with localhost defaults:

- `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_USER`, `MYSQL_PASSWORD`  
- `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`  

Pattern: `${MYSQL_HOST:localhost}`. Server port `8080`.

---

## 11. Docker

**Dockerfile** (multi-stage, commented):

1. Temurin 21 JDK Alpine — Maven wrapper, dependency cache, `package -DskipTests`  
2. Temurin 21 JRE Alpine — copy fat jar, `EXPOSE 8080`, `java -jar`  

**docker-compose.yml** (commented):

- `mysql` — image, credentials, `3306`, init SQL volume, healthcheck  
- `rabbitmq` — management image, `5672` + `15672`, healthcheck  
- `payflow` — `build: .`, `8080`, env hostnames `mysql`/`rabbitmq`, depends_on healthy  

---

## 12. Unit tests

Test `PaymentService` only (mock repository + notifier). JUnit 5 + Mockito + AssertJ.

**Method names (mandatory):**

```text
test<Method>_with<Condition>_with<Condition>..._returns<Result>
test<Method>_with<Condition>..._throws<Exception>
```

Append new tests at the end; helpers at the bottom.

**Required cases:**

1. `testCreate_withValidRequest_returnsPersistedPayment`  
2. `testGetStatus_withExistingId_returnsStatus`  
3. `testGetStatus_withUnknownId_throwsNotFound`  
4. `testUpdateStatus_withExistingId_withDifferentStatus_returnsUpdatedPayment`  
5. `testUpdateStatus_withExistingId_withDifferentStatus_notifiesMq`  
6. `testUpdateStatus_withExistingId_withSameStatus_returnsPaymentWithoutNotify`  
7. `testUpdateStatus_withUnknownId_throwsNotFound`  

No default `@SpringBootTest` that needs live MySQL/RabbitMQ.

---

## 13. Postman

Collection v2.1 under `postman/payflow.postman_collection.json` with `baseUrl` and `paymentId`, covering create, get status, update status.

---

## 14. README

Write for a newcomer. Section order:

1. Title, one-line purpose, stack  
2. What it does  
3. Architecture — three Mermaid diagrams, each with a title and 1–2 lines:  
   - Request path (flowchart)  
   - Status update sequence (sequenceDiagram with alt changed vs same)  
   - Application layers (controller/model → service → domain/repo/notifier → MySQL/RabbitMQ)  
4. API — table, statuses, seed note, curl examples, related URLs, RabbitMQ names  
5. How to run:  
   1. IntelliJ + Docker MySQL/RabbitMQ only  
   2. All three in Docker  
   3. Stop / restart / `down -v` to recreate DB  
6. Project layout + layer table  
7. How to run tests  

Share localhost URLs once. Do not put prompt/workflow narrative in the README; that stays in `PROMPT.md` / `ejercicio.md`.

---

## 15. Build order

1. Read `ejercicio.md` and lock scope  
2. Bootstrap project + trim pom  
3. `application.yml`  
4. Domain + repository  
5. `sql/init.sql`  
6. Event + notifier + Rabbit config  
7. `PaymentService`  
8. Model DTOs + controller  
9. Docker files  
10. Postman  
11. Unit tests  
12. README  
13. `./mvnw test`  
14. Smoke with Compose (deps only or full stack)  

---

## 16. Done when

- Create / get status / update status work  
- RabbitMQ notified only on real status change  
- All exercise deliverables present  
- Swagger UI works  
- Unit tests pass with the naming and cases above  
- Comments on classes and infra files  
- README is enough to run and understand the service alone  
