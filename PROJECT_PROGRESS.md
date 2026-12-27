# AI Customer Support Platform – Project Progress

> **Purpose:** This document is the current-state checkpoint for the project. It records completed work, verified implementation details, test results reported by the learner, outstanding tasks, and the exact next steps. Keep it synchronized with the actual GitHub repository and local code.

## 1. Repository snapshot

| Field | Current value |
|---|---|
| Repository | https://github.com/aksmind/ai-customer-support |
| Default branch | `main` |
| Latest inspected commit | `501eab8edf63b9d090f1b0cca3cbd17d832e6476` |
| Commit short SHA | `501eab8` |
| Last inspected | 2026-12-27 |
| Build tool | Maven (Maven Wrapper committed) |
| Java | 21 |
| Spring Boot | 4.2.1 |
| Database | PostgreSQL 17 |
| Current project phase | Phase 2 – Database, persistence and API integration testing |

**Important source-alignment note:**

The latest inspected GitHub commit is `501eab8`. The learner has subsequently added `TicketApiIntegrationTest` locally and reported that it passes. This latest test change has not yet been independently confirmed in the remote GitHub repository.

When continuing the project, inspect the latest remote commit and relevant files rather than assuming that every local change has already been pushed.

## 2. Current learning position

The project is being developed incrementally as a realistic backend engineering exercise, with the eventual goal of building an AI-powered customer support platform.

The implementation and learning approach is:

1. Understand the business requirement.
2. Understand the relevant concepts and design decisions.
3. Design the implementation.
4. Implement one manageable task at a time.
5. Write and execute tests.
6. Understand failure scenarios and trade-offs.
7. Document the implementation and prepare to explain it at Lead Developer level.

**Current focus:**

- Spring Boot application structure.
- Ticket domain modelling and business rules.
- PostgreSQL and Spring Data JPA.
- Dynamic filtering, pagination and sorting.
- Optimistic locking.
- REST API testing.
- Testcontainers-based integration testing.

Kafka integration is planned but should not begin until the core ticket service, persistence and API foundation are sufficiently complete.

## 3. Verified build and infrastructure configuration

### Maven and framework

- Spring Boot parent version: `4.2.1`.
- Java version: `21`.
- Maven Wrapper is committed.
- Spring MVC and Spring Data JPA are used.
- PostgreSQL driver is included.
- Validation, Lombok, Actuator and Springdoc OpenAPI are included.
- Test dependencies include Spring Boot test support, Mockito and Testcontainers.
- Spring Kafka was not present in the latest inspected `pom.xml` snapshot.

### PostgreSQL and local environment

- PostgreSQL 17 is configured through Docker Compose.
- Database: `support_db`.
- Local PostgreSQL port: `5432`.
- pgAdmin is configured on port `5050`.
- A persistent Docker volume is configured for PostgreSQL.
- Application configuration uses `jdbc:postgresql://localhost:5432/support_db`.
- JPA currently uses `spring.jpa.hibernate.ddl-auto=update`.
- SQL display and formatting are enabled.
- Open Session in View is disabled.
- Default pageable settings include page size 20 and maximum page size 100.
- Actuator exposes `health` and `info`.

**Production-readiness observations:**

- Database credentials currently used for local development should be externalized through environment variables or secrets before shared or production deployment.
- `ddl-auto=update` is a temporary development convenience. Introduce version-controlled database migrations before production-oriented schema evolution.

## 4. Implemented application structure

### Application and shared exception handling

Relevant files:

- `src/main/java/com/ticket/ai_customer_support/AiCustomerSupportApplication.java`
- `src/main/java/com/ticket/ai_customer_support/exception/GlobalExceptionHandler.java`
- `src/main/java/com/ticket/ai_customer_support/exception/InvalidSearchParameterException.java`
- `src/main/java/com/ticket/ai_customer_support/exception/TicketNotFoundException.java`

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
| GET | `/api/v1/tickets` | Search tickets with optional filters and pagination |
| PATCH | `/api/v1/tickets/{ticketId}/status` | Update ticket status |

The create endpoint returns `201 Created` and a `Location` response header.

The search endpoint supports optional:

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

### Ticket domain, application and persistence

Relevant files:

- `src/main/java/com/ticket/ai_customer_support/ticket/application/TicketService.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/domain/Ticket.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/domain/TicketCategory.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/domain/TicketPriority.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/domain/TicketStatus.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/domain/exception/InvalidTicketStatusTransitionException.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/infrastructure/persistence/TicketRepository.java`
- `src/main/java/com/ticket/ai_customer_support/ticket/infrastructure/persistence/specification/TicketSpecifications.java`

Observed implementation:

- `Ticket` is a JPA entity mapped to the `tickets` table.
- Ticket ID is a generated UUID.
- Customer ID is stored as a UUID.
- Subject has a maximum length of 150 characters.
- Description has a maximum length of 5,000 characters.
- Category, status and priority are stored as strings.
- New tickets default to `OPEN` status and `NORMAL` priority.
- `createdAt` and `updatedAt` are populated using entity lifecycle callbacks.
- `@Version` is used for optimistic locking.
- Database indexes exist for `(customer_id, created_at)` and `(status, created_at)`.
- `changeStatus` enforces the ticket status transition rules.
- Repeating the same status is treated as an idempotent operation.

Current ticket statuses:

- `OPEN`
- `IN_PROGRESS`
- `WAITING_FOR_CUSTOMER`
- `RESOLVED`
- `CLOSED`

Current priorities:

- `LOW`
- `NORMAL`
- `HIGH`
- `URGENT`

`TicketRepository` extends:

- `JpaRepository<Ticket, UUID>`
- `JpaSpecificationExecutor<Ticket>`

`TicketSpecifications.withFilters` dynamically builds predicates for optional customer, status and category filters.

`TicketService` provides transactional operations for:

- Creating tickets.
- Retrieving tickets by ID.
- Searching tickets.
- Updating ticket status.

The status update operation flushes the repository before mapping the response.

## 5. Testing implementation and current status

### Existing test files

The project contains the following test files:

- `src/test/java/com/ticket/ai_customer_support/AiCustomerSupportApplicationTests.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/api/TicketControllerTest.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/application/TicketServiceTest.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/infrastructure/persistence/TicketRepositoryTest.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/infrastructure/persistence/TicketOptimisticLockingTest.java`
- `src/test/java/com/ticket/ai_customer_support/config/AbstractIntegrationTest.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/api/TicketApiIntegrationTest.java` (latest locally added test; remote presence not yet confirmed)

### Controller tests

`TicketControllerTest` uses:

- `@WebMvcTest(TicketController.class)`
- `MockMvc`
- `@MockitoBean TicketService`

It tests controller behavior using a mocked service, including successful creation, validation failures, missing tickets, invalid UUIDs, pagination/sorting and invalid status transitions.

These are controller-slice tests. They do not verify actual database persistence.

### Repository tests

`TicketRepositoryTest` uses:

- `@DataJpaTest`
- PostgreSQL Testcontainers
- `TestEntityManager`
- Real JPA repository operations

Coverage includes saving and retrieving tickets, enum persistence, customer-specific queries, pagination and dynamic filtering.

The test `findAll_shouldReturnMatchingTicketsWhenSomeFiltersAreMissing` previously failed because the expected number of matching tickets did not match the actual result. The learner fixed this issue.

### Optimistic locking test

`TicketOptimisticLockingTest` verifies concurrent update behavior using separate transactions.

The test uses `@Version`-based optimistic locking and checks that a stale update produces an `ObjectOptimisticLockingFailureException`.

A previous compilation issue occurred because the entity uses `getTicketId()`, not `getId()`. This was corrected.

### Shared Testcontainers configuration

File:

`src/test/java/com/ticket/ai_customer_support/config/AbstractIntegrationTest.java`

The base class starts a static PostgreSQL container:

- Image: `postgres:17-alpine`
- Database: `support_test_db`
- Username: `support_test_user`
- Password: `support_test_password`

It registers the container's JDBC URL, username, password and driver class through `@DynamicPropertySource`.

**Reason for this design:**

An earlier test lifecycle issue occurred when a container was stopped after a test class while Spring's cached application context still referenced its old mapped port.

The shared static-container approach keeps the container alive across test classes that reuse the Spring context.

### New API integration test

File:

`src/test/java/com/ticket/ai_customer_support/ticket/api/TicketApiIntegrationTest.java`

Annotations:

- `@SpringBootTest`
- `@AutoConfigureMockMvc`
- Extends `AbstractIntegrationTest`

Test method:

`createTicket_shouldPersistTicketAndAllowRetrieval`

The test performs the following flow:

1. Generates a customer UUID.
2. Sends a POST request to `/api/v1/tickets`.
3. Verifies the `201 Created` response.
4. Verifies the `Location` response header.
5. Verifies the returned customer ID, subject, category, status and priority.
6. Extracts the generated ticket ID from the Location header.
7. Sends a separate GET request to `/api/v1/tickets/{ticketId}`.
8. Verifies that the ticket can be retrieved with the expected persisted data.

The test deliberately does not use `@Transactional` at the test-class level. The create request must commit its transaction before the subsequent GET request reads the ticket.

**Why this test matters:**

Unlike `TicketControllerTest`, this test loads the full Spring application context and uses the real service, repository and PostgreSQL Testcontainer. It verifies the end-to-end application request flow without mocking the persistence layer.

### Test execution results

| Test/build activity | Reported result |
|---|---|
| Repository test fix | Learner reported the issue fixed |
| Optimistic locking test | Added and compilation issue corrected |
| Shared Testcontainers configuration | Added to address container lifecycle issue |
| `mvnw.cmd clean install` | Learner reported successful execution before the latest API integration test was added |
| `TicketApiIntegrationTest` | Learner reported successful targeted execution |

Latest targeted command:

```powershell
.\mvnw.cmd -Dtest=TicketApiIntegrationTest test
```

**Verification distinction:** These results are learner-reported. The assistant has not independently executed Maven against the learner's local environment.

The next full build should be run after all recent changes:

```powershell
.\mvnw.cmd clean install
```

## 6. Phase status

| Phase | Status | Notes |
|---|---|---|
| 0 – Repository audit and foundation | Completed / ongoing maintenance | Repository, Maven, Java, Spring Boot and PostgreSQL foundation established. |
| 1 – Domain modelling and core ticket functionality | Substantially implemented | Ticket entity, status transitions, create/get/update operations exist. |
| 2 – Database and persistence | In progress | JPA, PostgreSQL, dynamic specifications, pagination, optimistic locking and Testcontainers tests implemented. |
| 3 – REST API engineering and testing | In progress | CRUD-related API operations, validation, exception handling, controller tests and first full API integration test exist. |
| 4 – Spring Boot internals and security | Not started as a dedicated phase | Actuator configured. Security and JWT authorization remain future work. |
| 5 – Kafka fundamentals and first integration | Not started | Spring Kafka integration is still pending. |
| 6 – Advanced Kafka and reliability | Not started | Depends on initial Kafka integration. |
| 7 – Asynchronous business workflows | Not started | Depends on event-driven integration. |
| 8 – Microservices evolution | Not started | Current implementation is a modular Spring Boot application. |
| 9 – Distributed systems and resilience | Not started | To be introduced as the architecture evolves. |
| 10 – AI integration | Planned | LLM-based classification, summaries and suggested replies are future capabilities. |
| 11 – Caching and performance | Not started | Establish performance baselines before optimization. |
| 12 – Observability and monitoring | Partially implemented | Actuator health/info configured. Metrics and distributed tracing remain future work. |
| 13 – Testing, deployment and DevOps | In progress | Maven Wrapper, Docker Compose, unit/slice tests and integration testing exist. CI/CD and deployment remain future work. |
| 14 – Production readiness and Lead Developer review | Not started | Final architecture, reliability, security and operational review. |

## 7. Known gaps and future review items

These are planned engineering reviews, not necessarily confirmed defects.

1. **Repository synchronization:** Confirm that the latest local changes, especially `TicketApiIntegrationTest`, are pushed to GitHub.
2. **Full test baseline:** Run `.\mvnw.cmd clean install` and record the final result.
3. **Database migrations:** Introduce Flyway or Liquibase instead of relying on `ddl-auto=update`.
4. **Secrets management:** Externalize database credentials.
5. **Customer ownership:** Decide whether customer identity remains an external service identifier or becomes a locally owned Customer model.
6. **Ticket lifecycle:** Test every allowed and rejected status transition.
7. **Priority management:** Define who or what can change ticket priority after creation.
8. **Audit history:** Design a way to record status, assignment and other important changes.
9. **API contract:** Review validation responses, pagination metadata, sorting and OpenAPI consistency.
10. **Concurrency:** Verify optimistic locking behavior under concurrent updates.
11. **Database query performance:** Review generated SQL and query plans before adding more indexes.
12. **Dependency compatibility:** Verify Springdoc and other dependency versions against the selected Spring Boot version.
13. **Security:** Add authentication, authorization and API security before exposing the application beyond local development.
14. **Kafka reliability:** When Kafka is introduced, cover retries, idempotency, dead-letter topics, delivery semantics and event consistency.

## 8. Immediate next-session plan

Continue in this order:

1. Confirm that `TicketApiIntegrationTest` is present in the latest GitHub commit.
2. Run the full Maven build and test suite.
3. Review the remaining API integration-test coverage.
4. Add integration tests for important scenarios such as validation failure, ticket not found and status updates.
5. Review the current persistence implementation and database schema.
6. Discuss database migration strategy and introduce Flyway or Liquibase when appropriate.
7. Review API behavior and edge cases.
8. Once the ticket service foundation is sufficiently tested, begin Kafka integration.

Do not jump to Kafka simply because it is part of the overall project vision. First establish a reliable ticket service and a verified persistence/API foundation.

## 9. Architecture and implementation decisions

| Decision | Current approach | Revisit when |
|---|---|---|
| Initial deployment model | Modular Spring Boot application | Independent deployment or scaling becomes necessary. |
| Primary database | PostgreSQL | A specific workload requires a different storage model. |
| Persistence | Spring Data JPA | Query complexity or measured performance justifies another approach. |
| Dynamic search | JPA Specifications | Search requirements become more complex. |
| Identifiers | UUID | Cross-system identity requirements change. |
| Concurrency control | Optimistic locking with `@Version` | Concurrency tests reveal additional requirements. |
| Pagination | Spring `Pageable` | Large-scale traversal requires keyset pagination. |
| Ticket lifecycle | Domain method `changeStatus` | Business lifecycle requirements change. |
| Local schema management | Hibernate `ddl-auto=update` | Before controlled team/production schema evolution. |
| Integration testing | Spring Boot Test + MockMvc + PostgreSQL Testcontainers | Additional infrastructure or external dependencies need integration testing. |
| API testing strategy | Controller slice tests plus full application integration tests | More endpoint and workflow coverage is required. |

## 10. Latest handoff checkpoint

- **Current phase:** Phase 2 – Database and persistence, progressing into Phase 3 API integration testing.
- **Completed in the latest learning session:** Added a full API integration test for ticket creation and retrieval.
- **Latest test result:** Learner reported that `TicketApiIntegrationTest` passed.
- **Important implementation detail:** The test uses `@SpringBootTest`, `@AutoConfigureMockMvc` and the shared PostgreSQL Testcontainer base class. It does not mock the service or repository.
- **Next exact task:** Synchronize the latest local test with GitHub, run the complete Maven build, and continue API integration-test coverage.
- **Do not start Kafka yet:** Complete the current ticket service foundation first.

For a new conversation, inspect the latest GitHub code before continuing. If the latest local changes are not pushed, request the relevant files or ask the learner to push them.

## 11. Update log

| Date | Update |
|---|---|
| 2026-12-27 | Initial progress document created from the earlier inspected GitHub snapshot. |
| 2026-12-27 | Updated repository checkpoint to reflect the latest inspected commit `501eab8`. Corrected the previously stale repository history note. |
| 2026-12-27 | Recorded the shared PostgreSQL Testcontainers setup and optimistic locking test. |
| 2026-12-27 | Added the `TicketApiIntegrationTest` checkpoint. Learner reported successful execution of `.\mvnw.cmd -Dtest=TicketApiIntegrationTest test`. Remote synchronization of this latest test remains to be confirmed. |

---

## Maintenance rules

1. Update this document after every meaningful development session.
2. Keep the latest inspected commit SHA accurate.
3. Distinguish remote repository facts from local changes and learner-reported test results.
4. Never mark a test as independently verified unless its actual execution result is available.
5. Update the phase status when meaningful work is completed.
6. Keep the immediate next-session plan specific and actionable.
7. Do not mark future architecture or implementation work as completed merely because it has been discussed.
