# AI Customer Support Platform – Project Progress

> **Purpose:** This is the current-state checkpoint for the project. Update it after each meaningful development/learning session. Unlike the roadmap, this document must describe what is actually present and verified.

## 1. Repository snapshot

| Field | Current verified value |
|---|---|
| Repository | https://github.com/aksmind/ai-customer-support |
| Visibility | Public |
| Default branch | `main` |
| Latest inspected commit | `51a40631729e08f9f4f220bb735cc7ac57ab48dd` |
| Commit short SHA | `51a4063` |
| Commit message | `Initial commit: AI Customer Support Platform` |
| Commit timestamp | 2026-12-27 03:38:05 UTC |
| Last inspected | 2026-12-27 |
| Build | Maven (Maven Wrapper is committed) |
| Java | 21 (`pom.xml`) |
| Spring Boot | 4.2.1 (`pom.xml`) |
| Database | PostgreSQL 17 (`compose.yaml`) |

**Important repository-state note:** At the time this file was prepared, the remote `main` branch exposed one commit, named `Initial commit: AI Customer Support Platform`. The earlier conversation said a repository test fix had been made, but the commit history currently inspected does not establish that later work was pushed. Before continuing, inspect the newest GitHub commit and the relevant test/source files. Do not assume the remote branch includes unpushed local changes.

## 2. Current learning position

- **Current phase:** Phase 2 – Database and persistence.
- **Current area:** Ticket persistence, dynamic filtering, pagination and repository behavior.
- **Last conversation checkpoint:** The learner reported fixing the test `findAll_shouldReturnMatchingTicketsWhenSomeFiltersAreMissing`.
- **What is verified remotely:** The repository snapshot includes a test with that method name. Its visible assertions include an expected total of 2 matching tickets when only `customerId` is supplied. The remote commit inspected is the initial commit, so this does not prove that the learner's latest local fix was pushed or that the test currently passes.
- **Next action:** Reconcile the latest local changes with the remote repository, inspect the complete current code and tests, then choose the next Phase 2 task based on actual gaps.

## 3. Verified build and infrastructure configuration

### Maven / framework

- `pom.xml` uses Spring Boot parent version `4.2.1`.
- Java and Maven compiler release are configured for Java 21.
- Maven Wrapper files are present (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/...`).
- Dependencies in the inspected `pom.xml` include Spring MVC, Spring Data JPA, PostgreSQL runtime driver, validation, Lombok, Actuator, Springdoc OpenAPI and Spring Boot test starters for Actuator, JPA, validation and MVC, plus Mockito Core.
- **No Spring Kafka dependency was present in the inspected `pom.xml` snapshot.** Kafka integration is therefore still a future phase unless a newer commit has since added it.

### PostgreSQL / local environment

- `compose.yaml` defines PostgreSQL `17` with database `support_db`, user `support_user` and a persistent Docker volume.
- The same Compose file defines pgAdmin on port `5050` and PostgreSQL port `5432`.
- `application.properties` connects to `jdbc:postgresql://localhost:5432/support_db`.
- JPA currently has `spring.jpa.hibernate.ddl-auto=update`, SQL display and formatting enabled, and Open Session in View disabled.
- Default pageable settings are configured: page size 20, maximum 100, zero-indexed parameters.
- Actuator exposes `health,info`.
- The inspected config contains development credentials directly in the file/Compose configuration. Treat these strictly as local-development placeholders; move them to environment variables/secrets before any shared or production deployment. Do not reuse these credentials outside local development.
- `ddl-auto=update` is acceptable only as a temporary learning/local-development convenience. Introduce a controlled schema migration strategy before production-oriented schema changes.

## 4. Verified source structure and implementation

The following files were present in the inspected `main` tree. Paths below are repository-relative.

### Application and shared exception handling

- `src/main/java/com/ticket/ai_customer_support/AiCustomerSupportApplication.java`
- `src/main/java/com/ticket/ai_customer_support/exception/GlobalExceptionHandler.java`
- `src/main/java/com/ticket/ai_customer_support/exception/InvalidSearchParameterException.java`
- `src/main/java/com/ticket/ai_customer_support/exception/TicketNotFoundException.java`

### Ticket API

- `ticket/api/TicketController.java`
- `ticket/api/dto/request/CreateTicketRequest.java`
- `ticket/api/dto/request/UpdateTicketStatusRequest.java`
- `ticket/api/dto/response/TicketPageResponse.java`
- `ticket/api/dto/response/TicketResponse.java`
- `ticket/api/mapper/TicketMapper.java`

Observed controller endpoints:

- `POST /api/v1/tickets` – create a ticket; returns `201 Created` and a Location header.
- `GET /api/v1/tickets/{ticketId}` – retrieve a ticket by ID.
- `GET /api/v1/tickets` – search with optional `customerId`, `status` and `category` filters plus pageable sorting.
- `PATCH /api/v1/tickets/{ticketId}/status` – request a status transition.

The controller validates requested sort fields against `createdAt`, `updatedAt`, `subject`, `status` and `category`.

### Ticket application/domain/persistence

- `ticket/application/TicketService.java`
- `ticket/domain/Ticket.java`
- `ticket/domain/TicketCategory.java`
- `ticket/domain/TicketPriority.java`
- `ticket/domain/TicketStatus.java`
- `ticket/domain/exception/InvalidTicketStatusTransitionException.java`
- `ticket/infrastructure/persistence/TicketRepository.java`
- `ticket/infrastructure/persistence/specification/TicketSpecifications.java`

Observed implementation details:

- `Ticket` is a JPA entity mapped to the `tickets` table.
- Ticket ID is a generated UUID; customer ID is currently stored as a UUID field.
- Ticket subject is limited to 150 characters and description to 5,000 characters at the column mapping level.
- Category, status and priority are persisted as strings.
- New tickets default to `OPEN` and `NORMAL`.
- `createdAt` and `updatedAt` are populated using entity lifecycle callbacks.
- `@Version` is used for optimistic locking.
- Table indexes currently exist for `(customer_id, created_at)` and `(status, created_at)`.
- `changeStatus` enforces an explicit transition graph; repeating the same status is treated as an idempotent operation.
- The current status values are `OPEN`, `IN_PROGRESS`, `WAITING_FOR_CUSTOMER`, `RESOLVED` and `CLOSED`.
- The current priority values are `LOW`, `NORMAL`, `HIGH` and `URGENT`.
- `TicketRepository` extends `JpaRepository<Ticket, UUID>` and `JpaSpecificationExecutor<Ticket>` and includes a customer-specific paginated finder.
- `TicketSpecifications.withFilters` dynamically adds customer, status and category predicates. When all filters are absent, it returns a conjunction (no filtering).
- `TicketService` contains transactional create, get-by-ID, search and update-status operations. Search uses the specification and a `Pageable`; status update flushes before building the response.

### Configuration and API documentation

- `src/main/resources/application.properties`
- `src/main/resources/static/openapi.yaml`

## 5. Tests present in the inspected repository

The following test files were present:

- `src/test/java/com/ticket/ai_customer_support/AiCustomerSupportApplicationTests.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/api/TicketControllerTest.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/application/TicketServiceTest.java`
- `src/test/java/com/ticket/ai_customer_support/ticket/infrastructure/persistence/TicketRepositoryTest.java`

The repository test contains `findAll_shouldReturnMatchingTicketsWhenSomeFiltersAreMissing`. The inspected method creates two tickets for one customer and one for another customer, queries with only the first customer ID, and asserts that two tickets match.

**Test execution status:** No Maven test execution was performed while preparing this document. Do not describe the suite as passing until the learner provides the actual command output or a trusted CI result.

## 6. Phase status

| Phase | Status | Evidence / notes |
|---|---|---|
| 0 – Repository audit and foundation | In progress / baseline inspected | Repository, Maven config, Java, Spring Boot, PostgreSQL and structure inspected. Local application build/run has not been independently verified in this checkpoint. |
| 1 – Domain modelling and core ticket functionality | Partially implemented | Ticket entity, category/priority/status, status transition rules and core create/get/status-change flows exist. Customer, agent, assignment, comments and full audit history are not confirmed in this snapshot. |
| 2 – Database and persistence | In progress | JPA entity, repository, dynamic specifications, pagination and repository tests exist. Need review schema/migration approach, query behavior, test execution and remaining persistence design. |
| 3 – REST API engineering and testing | Partially implemented | Core endpoints, DTO validation, global exception handling, sort allow-list and OpenAPI file exist. Coverage and contract completeness still need review. |
| 4 – Spring Boot internals and security | Not started as a project phase | Actuator is configured. Security/JWT/authorization implementation is not present in the inspected dependency list/tree. |
| 5 – Kafka fundamentals and first integration | Not started | No Kafka dependency or Kafka source package was present in the inspected snapshot. |
| 6 – Advanced Kafka and reliability | Not started | Depends on Phase 5. |
| 7 – Asynchronous business workflows | Not started | Depends on Kafka/event contracts. |
| 8 – Microservices evolution | Not started | Current code is one Spring Boot application. |
| 9 – Distributed systems and resilience | Not started | To be introduced when business flows require it. |
| 10 – AI integration | Planned | AI behavior not verified in inspected code. |
| 11 – Caching and performance | Not started | Establish measured baselines before optimization. |
| 12 – Observability and monitoring | Partially started | Actuator dependency and health/info exposure exist. Metrics, tracing and dashboards are not confirmed. |
| 13 – Testing, deployment and DevOps | Partially started | Maven Wrapper, Compose, and unit/slice-style test files exist. CI/CD and deployment are not confirmed. |
| 14 – Production readiness and Lead Developer review | Not started | Final architecture/operational review. |

## 7. Known gaps and questions to resolve

These are review items, not automatically defects. Decide them from requirements and implementation evidence.

1. **Remote/local source alignment:** Confirm whether the reported latest local repository-test fix and any later work have been pushed. The snapshot inspected for this document reports only the initial commit.
2. **Test baseline:** Run the full Maven test suite and record the exact command, environment and result.
3. **Database schema evolution:** Plan a migration tool and baseline migration before relying on schema changes beyond local learning.
4. **Development secrets:** Externalize PostgreSQL and pgAdmin credentials; ensure no real credentials are committed.
5. **Customer ownership:** Decide whether customer identity remains an external/customer-service ID or becomes a locally owned Customer model. This is a domain boundary decision, not just a JPA mapping choice.
6. **Ticket status lifecycle:** Review the transition graph against the intended support process and add focused tests for every allowed and rejected transition.
7. **Priority management:** Decide whether priority can be changed after creation and who/what is allowed to change it.
8. **Audit history:** Decide how status, assignment and other significant changes will be recorded. Do not assume entity timestamps are sufficient audit history.
9. **API behavior:** Review validation/error response conventions, page metadata, sort behavior and OpenAPI parity.
10. **Database concurrency:** Verify optimistic locking behavior under concurrent ticket updates with an integration test.
11. **Filtering and indexes:** Validate actual generated SQL and query plans; add indexes based on observed query patterns rather than speculative indexing.
12. **Version alignment:** Verify that all selected Springdoc and Spring Boot dependencies are compatible with the actual Spring Boot version when the build is run.

## 8. Immediate next-session plan

Do these in order before adding a new feature:

1. Re-fetch repository metadata, latest `main` commit and directory tree. Record the new SHA/date.
2. Compare the remote code with the learner's latest local changes. If the local fix is not pushed, ask for the push or the relevant source/test files; do not guess.
3. Inspect the full `TicketRepositoryTest`, `TicketSpecifications`, `TicketRepository`, `TicketService` and related controller test.
4. Ask for or review the latest output of `./mvnw test` (Windows: `mvnw.cmd test`) and resolve any failures before adding scope.
5. Review the Phase 2 database and persistence design, beginning with the existing entity mapping, optimistic locking, timestamp handling, and repository query behavior.
6. Select one concrete next task based on the verified code. Explain its business purpose and persistence concepts, then implement and test incrementally.

**Do not start Kafka integration yet merely because Kafka is part of the overall project vision.** Complete the core ticket/persistence/API foundation first, then proceed to Kafka in the roadmap sequence.

## 9. Architecture and implementation decisions recorded so far

| Decision / current design | Current understanding | Revisit when |
|---|---|---|
| Modular single Spring Boot application first | Keep one deployable application while domain boundaries are developing. | A demonstrated need for independent scaling/deployment or clear bounded contexts emerges. |
| PostgreSQL as primary relational store | Current local database for ticket persistence. | A specific workload requires another storage model. |
| Spring Data JPA with Specifications | Used for optional ticket search filters. | Query complexity/performance indicates another query approach is preferable. |
| UUID identifiers | Ticket and customer IDs are UUIDs in the current implementation. | Cross-system identity or storage requirements change. |
| Optimistic locking on Ticket | `@Version` is present. | Concurrency testing reveals required conflict/retry behavior. |
| Pageable API | Search endpoint accepts Spring `Pageable` and has configured limits. | Large-scale traversal or keyset pagination is needed. |
| Ticket lifecycle in domain method | `changeStatus` owns allowed transition logic. | New lifecycle requirements are introduced. |
| Automatic schema update for local development | `ddl-auto=update` is currently configured. | Before controlled team/prod schema evolution, migrate to versioned migrations. |

## 10. Latest handoff checkpoint

- **Current phase:** Phase 2 – Database and persistence.
- **Current subtask:** Reconcile GitHub with latest local work, verify repository tests, then continue the persistence review.
- **Last learner-reported result:** `findAll_shouldReturnMatchingTicketsWhenSomeFiltersAreMissing` was fixed locally in the previous learning session (not independently verified here).
- **Next exact task:** Inspect the latest committed/local `TicketRepositoryTest` and run the complete Maven test suite; then continue with the next persistence concern identified from the code.
- **Files to bring into a new conversation if GitHub does not contain the latest changes:** `pom.xml`, `application.properties`, `compose.yaml`, `Ticket.java`, `TicketRepository.java`, `TicketSpecifications.java`, `TicketService.java`, `TicketController.java`, `TicketRepositoryTest.java`, and the latest Maven test output.

---

## 11. Update log

| Date | Update |
|---|---|
| 2026-12-27 | Initial progress document created from the public GitHub `main` snapshot at commit `51a40631729e08f9f4f220bb735cc7ac57ab48dd`, plus the learner's latest conversation checkpoint. Local unpushed changes and test execution remain unverified. |

**Maintenance rule:** At the end of each meaningful work session, update Sections 1, 2, 5, 6, 7, 8, 9, 10 and this update log as appropriate. Keep the document factual and distinguish learner-reported results from independently verified repository/CI evidence.
