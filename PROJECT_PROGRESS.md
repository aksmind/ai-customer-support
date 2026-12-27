# AI Customer Support Platform – Project Progress

> **Purpose:** This document is the source of truth for the project's current development state and learning progress. It records architecture, implementation decisions, completed work, test results, known gaps, and the next actionable tasks.
>
> Keep remote GitHub state separate from local changes and learner-reported results.

## 1. Repository and Environment

| Field | Current value |
|---|---|
| Repository | https://github.com/aksmind/ai-customer-support |
| Default branch | `main` |
| Latest inspected remote commit | `8f4127bd8d1dc0d4488ac9445b535831303637ed` |
| Commit short SHA | `8f4127b` |
| Last inspected | 2026-12-27 |
| Build tool | Maven Wrapper |
| Java | 21 |
| Spring Boot | 4.2.1 |
| Database | PostgreSQL 17 |
| IDE | IntelliJ IDEA Community 2024.3 |
| Operating system | Windows |
| Current phase | Phase 2 – Database migrations and persistence, progressing into API integration testing |

### Local development commands

Run from the project root using PowerShell:

```powershell
.\mvnw.cmd clean install
```

Run a specific test:

```powershell
.\mvnw.cmd -Dtest=TicketApiIntegrationTest test
```

The project uses Docker Desktop and PostgreSQL Testcontainers for integration testing.

---

## 2. Project Objective

Build an AI-powered customer support and knowledge assistant using Java, Spring Boot, Kafka, PostgreSQL, and AI technologies.

The platform will eventually support:

- Ticket creation and lifecycle management.
- Asynchronous ticket processing.
- Notifications to support teams.
- Automatic ticket categorization and priority assignment.
- AI-generated ticket summaries.
- Sentiment analysis.
- Suggested support replies.
- Retrieval-Augmented Generation (RAG) over support documentation.
- AI agents capable of invoking approved business tools.
- Human approval for sensitive actions.

### Target architecture

The initial implementation is a modular Spring Boot application. It will evolve towards an event-driven architecture.

Expected high-level flow:

1. Customer creates a support ticket.
2. Ticket Service persists the ticket in PostgreSQL.
3. Ticket Service publishes a `TicketCreated` event to Kafka.
4. Notification Service consumes the event and notifies the support team.
5. Ticket Processing Service consumes the event and determines category and priority.
6. AI components later enrich the ticket with summaries, sentiment, and suggested responses.

**Important architectural principle:** Ticket Service should not synchronously invoke Notification Service or Ticket Processing Service. Kafka will provide asynchronous communication and reduce direct service coupling.

---

## 3. Learning and Implementation Approach

The project is being developed as a practical Lead Developer-level engineering exercise.

For every major feature:

1. Understand the business requirement.
2. Understand the underlying technical concepts.
3. Discuss architecture and trade-offs.
4. Implement the feature incrementally.
5. Write meaningful tests.
6. Understand failure scenarios and production considerations.
7. Document the implementation and its design rationale.

Prefer real-world examples and explain why a design decision is appropriate rather than merely showing code.

Do not jump ahead to Kafka or AI implementation until the ticket service foundation is sufficiently tested.

---

## 4. Current Technology Stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.2.1 |
| Build | Maven |
| API | Spring MVC / REST |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL 17 |
| Database migration | Flyway |
| Testing | JUnit 5, Mockito, AssertJ |
| Integration testing | Spring Boot Test, MockMvc, Testcontainers |
| API documentation | Springdoc OpenAPI |
| Containerization | Docker / Docker Compose |
| Future messaging | Apache Kafka / Spring Kafka |
| Future AI integration | Spring AI / LLM APIs |
| Future vector search | PostgreSQL pgvector or another suitable vector database |

---

## 5. Implemented Application Structure

### Application and exception handling

Relevant files:

- `src/main/java/com/ticket/ai_customer_support/AiCustomerSupportApplication.java`
- `src/main/java/com/ticket/ai_customer_support/exception/GlobalExceptionHandler.java`
- `src/main/java/com/ticket/ai_customer_support/exception/InvalidSearchParameterException.java`
- `src/main/java/com/ticket/ai_customer_support/exception/TicketNotFoundException.java`

Global exception handling is implemented for consistent API error responses.

### Ticket API

Relevant files:

- `src/main/java/com/ticket/ai_customer_support/ticket/api/TicketController.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/api/dto/request/CreateTicketRequest.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/api/dto/request/UpdateTicketStatusRequest.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/api/dto/response/TicketPageResponse.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/api/dto/response/TicketResponse.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/api/mapper/TicketMapper.java`

Implemented endpoints:

| HTTP method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/tickets` | Create a ticket |
| GET | `/api/v1/tickets/{ticketId}` | Retrieve a ticket |
| GET | `/api/v1/tickets` | Search tickets |
| PATCH | `/api/v1/tickets/{ticketId}/status` | Update ticket status |

The create endpoint returns `201 Created` and a `Location` header.

Search supports optional filters:

- `customerId`
- `status`
- `category`
- Pagination
- Sorting

Allowed sort fields:

- `createdAt`
- `updatedAt`
- `subject`
- `status`
- `category`

### Ticket domain and application layer

Relevant files:

- `ticket/application/TicketService.java`
- `ticket/domain/Ticket.java`
- `ticket/domain/TicketCategory.java`
- `ticket/domain/TicketPriority.java`
- `ticket/domain/TicketStatus.java`
- `ticket/domain/exception/InvalidTicketStatusTransitionException.java`

Implemented domain behavior:

- UUID-based ticket and customer identifiers.
- Subject length limited to 150 characters.
- Description length limited to 5,000 characters.
- Enum persistence using string values.
- New tickets default to `OPEN` and `NORMAL`.
- `createdAt` and `updatedAt` managed through entity lifecycle callbacks.
- Optimistic locking using `@Version`.
- Domain-level status transition validation.
- Repeating the current status is treated as an idempotent operation.

Ticket statuses:

- `OPEN`
- `IN_PROGRESS`
- `WAITING_FOR_CUSTOMER`
- `RESOLVED`
- `CLOSED`

Ticket priorities:

- `LOW`
- `NORMAL`
- `HIGH`
- `URGENT`

### Persistence layer

Relevant files:

- `ticket/infrastructure/persistence/TicketRepository.java`
- `ticket/infrastructure/persistence/specification/TicketSpecifications.java`

`TicketRepository` extends:

- `JpaRepository<Ticket, UUID>`
- `JpaSpecificationExecutor<Ticket>`

Dynamic filtering is implemented using JPA Specifications.

Database indexes support:

- `(customer_id, created_at)`
- `(status, created_at)`

---

## 6. Database Configuration and Flyway

### Local PostgreSQL database

| Property | Value |
|---|---|
| Database | `support_db` |
| Username | `support_user` |
| Port | `5432` |
| PostgreSQL version | 17 |
| Existing ticket records before Flyway | 8 |

The existing local database must be preserved. Do not drop or recreate it during migration work.

### Flyway integration

Flyway has been introduced for version-controlled database schema management.

Dependencies:

- `spring-boot-starter-flyway`
- `flyway-database-postgresql`

**Important Spring Boot 4 detail:** The Flyway engine dependency alone is not sufficient for Spring Boot's Flyway auto-configuration integration. The Spring Boot Flyway starter provides the required integration.

### Migration configuration

Permanent configuration in `application.properties`:

```properties
# JPA Configuration
spring.jpa.hibernate.ddl-auto=validate

# Flyway Configuration
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
```

Hibernate uses `validate` rather than `update` because Flyway owns schema changes.

### Initial migration

File:

`src/main/resources/db/migration/V1__create_tickets_table.sql`

The migration creates:

- `tickets` table.
- UUID primary key.
- Customer ID.
- Subject and description.
- Category, status and priority.
- Creation and update timestamps.
- Optimistic locking version column.
- Category, status and priority check constraints.
- Customer/creation-date index.
- Status/creation-date index.

### Existing database baseline

The existing local database already contained the tickets table and eight records.

To preserve it, Flyway was configured temporarily with:

```properties
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=1
```

The learner executed:

```sql
SELECT * FROM flyway_schema_history;
```

The result confirmed:

| Field | Value |
|---|---|
| Version | `1` |
| Type | `BASELINE` |
| Description | `<< Flyway Baseline >>` |
| Success | `true` |

This confirms that the existing local database was baselined at version 1.

**What this means:**

- Existing local database: Flyway records the baseline and does not execute V1 against the existing tables.
- Fresh Testcontainers database: Flyway executes V1 and creates the schema from scratch.
- Baseline does not execute or validate the V1 SQL against the existing schema. The schema must be compared with the migration definition.

The temporary baseline properties should be removed after the one-time baseline operation. Keep Flyway enabled and Hibernate schema validation enabled.

### Flyway implementation status

- [x] Add Flyway dependencies.
- [x] Add V1 migration.
- [x] Change Hibernate DDL mode to `validate`.
- [x] Preserve the existing local database.
- [x] Successfully baseline the existing database at version 1.
- [x] Run `mvn clean install` successfully after Flyway changes.
- [x] Add `FlywayMigrationTest` for fresh database migration verification.
- [ ] Confirm the existing local ticket count remains 8.
- [ ] Confirm temporary baseline properties have been removed.
- [ ] Explicitly review the fresh database migration test result if further verification is needed.

---

## 7. Testing Implementation

### Existing test files

- `AiCustomerSupportApplicationTests.java`
- `ticket/api/TicketControllerTest.java`
- `ticket/application/TicketServiceTest.java`
- `ticket/infrastructure/persistence/TicketRepositoryTest.java`
- `ticket/infrastructure/persistence/TicketOptimisticLockingTest.java`
- `ticket/infrastructure/persistence/FlywayMigrationTest.java`
- `ticket/api/TicketApiIntegrationTest.java`
- `config/AbstractIntegrationTest.java`

### Controller tests

`TicketControllerTest` uses:

- `@WebMvcTest`
- `MockMvc`
- `@MockitoBean`

It verifies controller behavior without starting the full persistence stack.

### Repository tests

`TicketRepositoryTest` uses:

- `@DataJpaTest`
- PostgreSQL Testcontainers
- `TestEntityManager`

It verifies real database persistence, retrieval, pagination, and dynamic filtering.

A previous filtering test failed because the expected number of matching records did not match the actual result. The learner fixed the issue.

### Optimistic locking

`TicketOptimisticLockingTest` verifies concurrent update behavior using `@Version`.

The test checks that a stale update results in an `ObjectOptimisticLockingFailureException`.

### Shared Testcontainers configuration

File:

`src/test/java/com/ticket/ai_customer_support/config/AbstractIntegrationTest.java`

The base class starts a shared PostgreSQL container:

- Image: `postgres:17-alpine`
- Database: `support_test_db`
- Username: `support_test_user`
- Password: `support_test_password`

Dynamic properties register the container's JDBC URL and credentials.

A shared static container is used to avoid a container lifecycle issue where Spring's cached application context continued referencing a stopped container.

### API integration tests

File:

`src/test/java/com/ticket/ai_customer_support/ticket/api/TicketApiIntegrationTest.java`

Uses:

- `@SpringBootTest`
- `@AutoConfigureMockMvc`
- Shared PostgreSQL Testcontainers configuration.

The test suite covers:

1. Creating a ticket and retrieving the persisted ticket.
2. Updating ticket status.
3. Returning 404 when a ticket does not exist.
4. Returning 400 for an invalid request.
5. Returning 409 for an invalid status transition.
6. Searching tickets and returning only matching records.

These tests exercise the actual controller, service, repository, and database rather than mocking the persistence layer.

The test class deliberately avoids class-level `@Transactional`, so the create request can commit before the subsequent GET request.

### Flyway migration test

File:

`src/test/java/com/ticket/ai_customer_support/ticket/infrastructure/persistence/FlywayMigrationTest.java`

The test verifies:

- The `tickets` table exists.
- The expected indexes exist.
- Flyway records successful version 1 migration.

This test is particularly important because it uses a fresh Testcontainers database. Unlike the local database, the test database should execute V1 rather than merely baseline an existing schema.

### Test execution status

| Test/build activity | Status |
|---|---|
| Repository filtering test fix | Learner reported fixed |
| Optimistic locking test | Implemented |
| API integration tests | Learner reported targeted test success |
| Local Flyway baseline | Confirmed successful |
| Full `mvn clean install` after Flyway changes | **Successful – learner confirmed** |
| Fresh database migration test | Included in full build; explicit individual test result not separately recorded |

The full Maven build was reported successful after the Flyway changes.

The assistant does not independently execute Maven on the learner's local machine. Test results are recorded based on the actual execution results shared by the learner.

---

## 8. Current Phase Status

| Phase | Status |
|---|---|
| Repository and project foundation | Completed |
| Ticket domain and core functionality | Substantially implemented |
| PostgreSQL persistence | Implemented |
| Dynamic filtering and pagination | Implemented |
| Optimistic locking | Implemented |
| Database migration with Flyway | Implemented; baseline and full build successful |
| REST API integration testing | In progress |
| Kafka fundamentals and first integration | Not started |
| Advanced Kafka and reliability | Not started |
| Asynchronous notification and processing workflows | Not started |
| Microservices evolution | Planned |
| Distributed systems and resilience | Planned |
| Spring AI / LLM integration | Planned |
| RAG and vector search | Planned |
| AI agents and tool calling | Planned |
| Observability and monitoring | Partially implemented |
| Security and authorization | Not started |
| Deployment and production readiness | Planned |

---

## 9. Important Engineering Decisions

| Concern | Current decision |
|---|---|
| Initial architecture | Modular Spring Boot application |
| Primary database | PostgreSQL |
| ORM | Hibernate / Spring Data JPA |
| Dynamic filtering | JPA Specifications |
| Identifier strategy | UUID |
| Concurrency | Optimistic locking |
| API pagination | Spring `Pageable` |
| Ticket lifecycle | Domain-level status transition method |
| Schema management | Flyway |
| Hibernate DDL mode | `validate` |
| Integration testing | PostgreSQL Testcontainers |
| Future inter-service communication | Kafka events |
| Future AI integration | Spring AI and LLM APIs |

### Decisions to revisit

- Whether customer identity should remain an external service identifier or become a locally owned Customer model.
- Whether ticket status changes require a dedicated audit-history table.
- Whether priority changes should be manual, rule-based, or AI-assisted.
- Whether high-volume ticket searches will require keyset pagination.
- Whether the outbox pattern should be introduced when Kafka publishing is implemented.

---

## 10. Known Gaps and Production Considerations

1. Externalize local database credentials using environment variables or secrets.
2. Verify the existing local ticket count remains unchanged after baseline.
3. Confirm temporary Flyway baseline properties have been removed.
4. Test every allowed and rejected ticket status transition.
5. Review validation and error response consistency.
6. Review API contract and OpenAPI documentation.
7. Add audit history for important ticket changes.
8. Review database indexes using realistic queries and execution plans.
9. Add authentication and authorization before external exposure.
10. Add Kafka retries, idempotent consumers, dead-letter topics, and event consistency.
11. Add metrics, distributed tracing, and structured logging.
12. Establish performance baselines before optimization.
13. Add CI/CD and deployment automation.

These are future review items, not necessarily confirmed defects.

---

## 11. Immediate Next-Session Plan

Continue in this order:

1. Confirm the local database still contains all 8 tickets.
2. Confirm the temporary Flyway baseline properties have been removed.
3. Review the Flyway migration test and the full Maven test report.
4. Review the complete API integration-test coverage.
5. Inspect the final schema and persistence behavior.
6. Address any remaining API or database edge cases.
7. Update this document with any additional verification.
8. Once the ticket service foundation is stable, begin Kafka integration.

**Next major learning phase: Kafka integration with Spring Boot.**

Before implementation, understand:

- Why Kafka is needed in this architecture.
- Producers, consumers, brokers, topics and partitions.
- Message keys and ordering.
- Consumer groups and offset management.
- Delivery semantics.
- Retry and dead-letter strategies.
- Idempotent event processing.

Then implement the first `TicketCreated` event flow.

---

## 12. Update Log

| Date | Update |
|---|---|
| 2026-12-27 | Initial project progress document created. |
| 2026-12-27 | Ticket domain, persistence, API, and integration-testing progress documented. |
| 2026-12-27 | API integration tests added for ticket creation, retrieval, status update, validation, and search. |
| 2026-12-27 | Remote repository checkpoint advanced to commit `8f4127b` (`added flyway migration`). |
| 2026-12-27 | Flyway integration and V1 ticket-table migration added. |
| 2026-12-27 | Spring Boot 4 Flyway starter integration addressed. |
| 2026-12-27 | Existing local database successfully baselined at version 1; existing data preserved. |
| 2026-12-27 | Full `mvn clean install` reported successful after Flyway changes. |
| 2026-12-27 | Flyway implementation checkpoint completed; next focus is final API/persistence review before Kafka integration. |

---

## Maintenance Rules

1. Update this document after every meaningful development session.
2. Keep the latest inspected remote commit SHA accurate.
3. Distinguish remote repository state from local uncommitted changes.
4. Record test results only when actual execution output is available.
5. Never mark a planned feature as implemented merely because it has been discussed.
6. Keep the immediate next-session plan actionable.
7. Preserve existing local database data unless an explicitly approved migration strategy says otherwise.
8. Continue with one manageable implementation task at a time.