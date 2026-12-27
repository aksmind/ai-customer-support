# AI Customer Support Platform – Project Roadmap

> **Purpose:** This document is the long-term product, engineering and learning roadmap for the AI Customer Support Platform. It is intentionally independent of ChatGPT conversation history.
>
> **Repository:** https://github.com/aksmind/ai-customer-support  
> **Default branch:** `main`

---

## 1. Project vision

Build a realistic, production-oriented customer-support platform using Java, Spring Boot, PostgreSQL, Apache Kafka and AI capabilities. The project should become a substantial engineering portfolio project and, equally importantly, a hands-on learning environment for developing senior/Lead Developer skills.

The platform will allow customers to raise and track support tickets for matters such as payments, accounts, cards, refunds and other issues. Support agents will eventually be able to review, prioritize, assign and resolve tickets. The platform will also support asynchronous workflows, notifications, audit history, AI-assisted support and operational monitoring.

This is not intended to be a collection of disconnected tutorials. New concepts must be introduced through real requirements in this application and integrated into the existing codebase.

## 2. Engineering principles

1. **Build incrementally.** Start with a sound modular Spring Boot application. Introduce distributed services only when there is a genuine business or technical reason.
2. **Model the business before choosing technology.** Establish domain concepts, invariants, lifecycle rules and data ownership before adding infrastructure.
3. **Prefer understandable solutions.** Use patterns and libraries because they solve a concrete problem, not to make the project look more complex.
4. **Preserve working code.** Inspect the current repository before changing files. Explain why a modification is necessary and avoid broad rewrites.
5. **Test behavior, not just implementation details.** Add focused unit, slice, integration, contract and end-to-end tests where appropriate.
6. **Design for failure.** For asynchronous and distributed workflows, explicitly reason about duplicates, retries, timeouts, partial failures, ordering and data consistency.
7. **Make security and operations part of design.** Do not leave authorization, observability, configuration hygiene or production-readiness until the very end.
8. **Keep documentation current.** Update `PROJECT_PROGRESS.md` after each meaningful working session and update this roadmap when scope or sequencing changes.
9. **Do not claim verification without evidence.** A test is only marked as passing when its actual execution result or trusted CI result is available.
10. **Keep secrets out of Git.** Move credentials and environment-specific values to environment variables or a secrets manager before production-oriented deployment.

## 3. Target product capabilities

The eventual platform is expected to support the following capabilities. They are target capabilities, not claims that they already exist.

### Customer and ticket management
- Customer identity and profile management.
- Ticket creation, retrieval, search and filtering.
- Categories, priorities, statuses and controlled ticket lifecycle transitions.
- Assignment to support agents or teams.
- Customer and agent comments or conversations.
- Attachments, subject to file-storage and security design.
- Ticket history and audit trail.
- Search, pagination and sorting suitable for growing data volumes.

### Workflow and integration
- Event-driven ticket lifecycle notifications.
- Reliable asynchronous processing with Kafka.
- Email or other notification channels (provider to be selected when needed).
- Integration with external customer/account/payment systems through well-defined boundaries.
- Retry, dead-letter handling, idempotency and reconciliation.

### AI-assisted support
- Ticket category and priority suggestions.
- Ticket summarization.
- Suggested responses for support agents.
- Knowledge-base search and retrieval-augmented generation (RAG).
- Human review and override of AI output.
- Monitoring of AI quality, latency, cost and failure behavior.

### Operational capabilities
- Authentication and role-based authorization.
- Structured logs, metrics, traces and correlation IDs.
- Health checks and operational dashboards.
- Automated tests and CI/CD.
- Containerized local development and a documented deployment path.

## 4. Roadmap at a glance

| Phase | Focus | Completion outcome |
|---|---|---|
| 0 | Repository audit and foundation | Existing baseline understood and documented |
| 1 | Domain modelling and core ticket behavior | Coherent ticket domain and required core workflows |
| 2 | Database and persistence | Reliable schema, repositories, querying and transaction behavior |
| 3 | REST API engineering and testing | Stable, validated, documented and tested API contracts |
| 4 | Spring Boot internals and security | Secure application with understood framework behavior |
| 5 | Kafka fundamentals and first integration | First real event producer/consumer workflow |
| 6 | Advanced Kafka and reliability | Resilient, observable and duplicate-safe event processing |
| 7 | Asynchronous business workflows | End-to-end event-driven ticket workflows |
| 8 | Microservices evolution | Justified service boundaries and service communication |
| 9 | Distributed systems and resilience | Explicit consistency, failure and recovery strategies |
| 10 | AI integration | Useful AI-assisted customer-support capabilities |
| 11 | Caching and performance | Measured improvements and scalable access patterns |
| 12 | Observability and monitoring | Useful logs, metrics, traces and operational diagnostics |
| 13 | Testing, deployment and DevOps | Repeatable build, test, container and deployment workflow |
| 14 | Production readiness and Lead Developer review | Reviewed architecture, trade-offs and operational readiness |

Phases can overlap when there is a strong reason, but their completion criteria must not be skipped. The phase number alone does not mean every item in an earlier phase is automatically complete.

---

## 5. Detailed phases and completion criteria

### Phase 0 – Repository audit and foundation

**Objective:** Establish a verified baseline and understand the existing project before extending it.

Work items:
- Inspect the repository structure, default branch and latest commit.
- Verify Java, Spring Boot, Maven and dependency versions from the actual build files.
- Review application configuration, profiles, container files and database settings.
- Understand package boundaries and the current request-to-database flow.
- Identify the current domain model, API contracts, exception handling and tests.
- Establish local run, database startup and test commands.
- Identify configuration values that must not be committed as secrets.
- Record architectural decisions and unresolved questions.

**Exit criteria:** A reliable baseline is documented, the application can be built and its current tests can be run, and known risks or gaps are recorded. Do not mark the phase complete based solely on reading files; runtime verification is required where possible.

### Phase 1 – Domain modelling and core ticket functionality

**Objective:** Build a coherent business model and enforce ticket rules in the domain/application layers.

Work items:
- Define core concepts and ownership: Customer, Ticket, TicketCategory, TicketPriority, TicketStatus, Agent, Team, Comment/Message and TicketHistory/AuditEvent.
- Decide which concepts require their own persistence identity and lifecycle.
- Define ticket lifecycle transitions and invalid-transition behavior.
- Define creation, assignment, reassignment, escalation, resolution, closure and reopening rules as business requirements dictate.
- Establish domain invariants and where each validation belongs (API boundary, application service or domain model).
- Avoid introducing entity relationships prematurely; decide whether IDs or explicit JPA relationships best fit each boundary.
- Add tests for domain rules and important use cases.

**Exit criteria:** Core ticket use cases and lifecycle rules are documented, implemented and tested; domain responsibilities are clear; invalid business operations are rejected consistently.

### Phase 2 – Database and persistence

**Objective:** Understand and implement durable, correct and efficient persistence.

Work items:
- Review entity mapping, identifiers, constraints, enum mapping, timestamps and optimistic locking.
- Design tables, nullability, uniqueness, foreign keys and indexes based on real queries.
- Understand JPA entity lifecycle, persistence context, dirty checking, flush and clear.
- Understand owning/inverse sides and one-to-one, one-to-many and many-to-many relationships before introducing them.
- Implement repositories and dynamic filtering using the simplest maintainable approach; use Specifications/Criteria where useful.
- Implement pagination and sorting with deterministic ordering and safe sort-field validation.
- Learn transaction boundaries, propagation, isolation, rollback rules and proxy/self-invocation limitations.
- Investigate lazy/eager loading, N+1 queries, fetch joins, entity graphs and DTO projections.
- Review SQL generated by Hibernate and analyze query plans with PostgreSQL.
- Add appropriate database constraints and indexes; validate indexes against query patterns.
- Use schema migration tooling (for example, Flyway or Liquibase) before production-oriented schema evolution; avoid relying indefinitely on automatic schema updates.
- Test persistence behavior against PostgreSQL, not only mocks or an in-memory substitute.

**Exit criteria:** Schema and persistence behavior are understood; important queries are tested; pagination/filtering and transaction behavior are reliable; schema evolution strategy is documented; no known critical persistence issue remains.

### Phase 3 – REST API engineering and testing

**Objective:** Provide predictable, maintainable and well-tested HTTP contracts.

Work items:
- Review resource naming, HTTP methods, status codes and idempotency expectations.
- Define request/response DTOs and validation rules.
- Standardize error response shape, error codes and validation details.
- Apply consistent global exception handling.
- Verify pagination, sorting, filtering and input-boundary behavior.
- Document APIs with OpenAPI and keep the specification aligned with implementation.
- Discuss API versioning and backward compatibility.
- Add controller/slice tests, service unit tests and PostgreSQL integration tests.
- Test boundary conditions, malformed inputs, missing records and invalid state transitions.
- Add contract tests when another service or external consumer depends on the API.

**Exit criteria:** API contracts are documented, validation and error behavior are consistent, and important success/failure paths have automated tests.

### Phase 4 – Spring Boot internals and security

**Objective:** Understand framework behavior and secure access to the platform.

Work items:
- Dependency injection, bean creation, scopes, lifecycle and configuration binding.
- Spring MVC request processing and the roles of filters, interceptors and argument resolvers.
- Proxy-based behavior, `@Transactional`, method visibility and self-invocation limitations.
- Spring Security filter chain and authentication/authorization flow.
- Authentication versus authorization; roles, authorities and resource ownership checks.
- JWT structure, validation, expiry, refresh/revocation considerations and key management.
- Secure password handling if local credentials are supported.
- CORS, CSRF, input validation, rate limiting and security headers as relevant to the chosen client model.
- Actuator endpoint exposure and health/readiness considerations.

**Exit criteria:** Protected endpoints enforce the intended access rules, security configuration is tested, and framework mechanisms used by the application are understood.

### Phase 5 – Kafka fundamentals and first integration

**Objective:** Learn Kafka from first principles and deliver one real event-driven workflow.

Work items:
- Understand the problems Kafka solves and when a database, synchronous API or message broker is more appropriate.
- Learn broker, cluster, topic, partition, replica, leader, record, key, offset and log retention concepts.
- Understand producers, consumers, consumer groups, partition assignment and ordering guarantees.
- Learn serialization formats and schema compatibility concerns.
- Configure Kafka locally for development and understand advertised listeners and connectivity.
- Add Spring Kafka dependencies and producer/consumer configuration based on the actual project's Spring Boot version.
- Define a versioned event contract, for example `TicketCreated` or `TicketStatusChanged`.
- Publish an event at the correct point in the application workflow.
- Consume and process the event in a separate component with clear responsibilities.
- Add tests and a local demonstration of the event flow.

**Exit criteria:** A business action reliably creates an event that a consumer can receive and process; the event contract and local setup are documented; basic failure behavior is understood.

### Phase 6 – Advanced Kafka and production reliability

**Objective:** Make asynchronous processing robust under retries, duplication, load and failure.

Work items:
- Producer acknowledgments, retries, idempotence and delivery semantics.
- Consumer offset commits and acknowledgment modes.
- At-most-once, at-least-once and practical effectively-once processing.
- Idempotent consumer design and duplicate detection.
- Retry topics or bounded retry/backoff strategies and dead-letter topics.
- Poison-message handling and operational replay procedures.
- Ordering guarantees and partition-key selection.
- Consumer scaling, rebalancing, lag and throughput tuning.
- Schema evolution and compatibility rules.
- Kafka transactions where they solve a justified problem; distinguish them from database transaction atomicity.
- Transactional outbox and, where relevant, inbox/deduplication patterns.
- Integration tests using real Kafka infrastructure (for example, Testcontainers).

**Exit criteria:** Failure and duplicate scenarios are tested; retry/DLT behavior is documented; consumers are safe to scale; event contract evolution and operational recovery are understood.

### Phase 7 – Asynchronous business workflows

**Objective:** Use messaging for meaningful business processes, not merely a demonstration producer/consumer.

Potential workflows:
- Ticket created → publish event → notify customer/agent and write audit activity.
- Ticket assigned → notify the assigned team/agent.
- Ticket status changed → update notification and reporting workflows.
- Ticket resolved → request customer feedback.
- SLA approaching/breached → trigger escalation workflow.

Work items:
- Map event ownership and consumers for each workflow.
- Define which actions are synchronous and which are asynchronous.
- Decide how the user/API learns that asynchronous work is pending or failed.
- Handle retries, duplicate delivery, ordering and out-of-order events.
- Establish event correlation and traceability.
- Define reconciliation and replay procedures for important workflows.

**Exit criteria:** At least one complete business workflow spans the ticket action and asynchronous side effects with observable, tested failure handling.

### Phase 8 – Evolving into microservices

**Objective:** Introduce independently deployable services only when domain boundaries justify them.

Candidate services (subject to domain analysis):
- Ticket Service.
- Customer Service.
- Agent/Workforce Service.
- Notification Service.
- AI Support Service.

Work items:
- Identify bounded contexts and ownership of data.
- Decide which modules should remain modular-monolith components and which deserve independent deployment.
- Define service APIs and event contracts.
- Establish database ownership; avoid shared-table coupling.
- Understand synchronous REST versus asynchronous events and their trade-offs.
- Introduce API Gateway, configuration management and service discovery only when useful.
- Handle authentication propagation, service-to-service identity and authorization.
- Add contract tests and local multi-service orchestration.

**Exit criteria:** Service boundaries, data ownership and communication contracts are documented; services can be developed and deployed independently without accidental shared-database coupling.

### Phase 9 – Distributed systems and resilience

**Objective:** Design for partial failure and consistency across service boundaries.

Work items:
- Timeouts, bounded retries, exponential backoff and jitter.
- Circuit breaker, bulkhead and rate limiter.
- Idempotency keys and duplicate request protection.
- Saga orchestration/choreography and compensating actions.
- CQRS where read/write needs justify it.
- Eventual consistency, stale reads and user-visible state transitions.
- Outbox/inbox patterns and distributed transaction limitations.
- Optimistic/pessimistic locking and concurrency across workflows.
- Caching consistency and invalidation considerations.
- Graceful degradation, load shedding and recovery procedures.

**Exit criteria:** Important cross-service workflows have explicit consistency and recovery designs; resilience mechanisms are tested under failure conditions.

### Phase 10 – AI integration

**Objective:** Add AI capabilities that materially improve customer support while preserving control and reliability.

Work items:
- Select a concrete initial use case such as ticket classification or agent-assist summarization.
- Define model/provider interface and keep provider-specific code behind an adapter.
- Design prompt templates, versioning, input/output validation and structured responses.
- Integrate a knowledge base and retrieval-augmented generation (RAG) where useful.
- Evaluate chunking, embeddings, vector search, retrieval quality and source attribution.
- Add human review/override for consequential recommendations.
- Apply privacy, data minimization and redaction to customer information.
- Handle timeouts, rate limits, token/cost limits, provider outages and fallback behavior.
- Evaluate quality, latency, cost, bias and hallucination risk with representative test data.

**Exit criteria:** At least one useful AI feature works end-to-end, has clear human control and fallback behavior, and is evaluated against documented criteria.

### Phase 11 – Caching and performance engineering

**Objective:** Measure and improve performance without sacrificing correctness.

Work items:
- Establish baseline latency, throughput and resource measurements.
- Learn Redis data structures and use cases.
- Choose cache-aside or other strategies based on access patterns.
- Define TTL, invalidation and stale-data rules.
- Analyze indexes and PostgreSQL execution plans.
- Tune connection pools and database access patterns.
- Address N+1 queries, oversized payloads and inefficient pagination.
- Learn keyset pagination and streaming/backpressure for large datasets.
- Understand JVM memory, GC, thread pools and concurrency bottlenecks.
- Run load and stress tests; document before/after measurements.

**Exit criteria:** Performance work is supported by measurements, bottlenecks are explained and important targets are met or trade-offs documented.

### Phase 12 – Observability and monitoring

**Objective:** Make application and distributed workflow behavior diagnosable.

Work items:
- Structured logging with consistent fields.
- Correlation IDs and trace/context propagation across HTTP and Kafka.
- Spring Boot Actuator and Micrometer metrics.
- Distributed tracing and OpenTelemetry.
- Metrics for API latency/errors, database pool, Kafka consumer lag and retry/DLT rates.
- Dashboards and meaningful alerts.
- Health, readiness and liveness checks.
- Log/trace redaction and retention considerations.
- Troubleshooting exercises using deliberately introduced failures.

**Exit criteria:** A request/event can be traced across relevant components; key health and failure signals are visible; runbooks cover common incidents.

### Phase 13 – Testing, deployment and DevOps

**Objective:** Make development, verification and deployment repeatable.

Work items:
- Unit, slice, integration, contract and end-to-end test strategy.
- Testcontainers for PostgreSQL and Kafka where appropriate.
- Reliable test data setup, cleanup and isolation.
- Dockerfiles and Docker Compose for local dependencies/services.
- CI pipeline for build, tests, static checks and security/dependency scans.
- Environment-specific configuration and secret management.
- Deployment fundamentals and rollback strategy.
- Introductory AWS learning: core compute, networking, IAM, managed database/messaging alternatives, storage and monitoring.
- Document local setup and deployment steps.

**Exit criteria:** A clean checkout can be built and tested; local infrastructure can be started predictably; deployment steps and configuration requirements are documented.

### Phase 14 – Production readiness and Lead Developer review

**Objective:** Review the system as an owner of a production service and prepare to explain its design in senior/Lead Developer interviews.

Work items:
- Review architecture and domain boundaries.
- Perform capacity estimation for APIs, database, Kafka and AI usage.
- Review security, privacy, secrets and access controls.
- Review availability, backup/restore, disaster recovery and data retention.
- Define SLOs/SLIs, alert thresholds and incident response approach.
- Review scaling limits and single points of failure.
- Document important architecture decisions (ADRs) and trade-offs.
- Perform threat modelling and failure-mode analysis for critical workflows.
- Run architecture/design review and identify technical debt.
- Prepare architecture diagrams, sequence diagrams and interview narratives.

**Exit criteria:** The system has a coherent architecture and operational story; major risks and trade-offs are documented; the implementation can be explained and defended at Lead Developer level.

---

## 6. Standard implementation workflow

For every meaningful feature, follow this sequence:

1. **Requirement:** Explain the business problem and acceptance criteria.
2. **Concepts:** Teach the underlying technology from fundamentals to the level needed for the task.
3. **Design:** Explain components, data flow, boundaries, alternatives and trade-offs.
4. **Implementation plan:** List exact files to inspect/create/modify and the reason for each change.
5. **Incremental coding:** Implement one logical step at a time, preserving existing conventions.
6. **Verification:** Provide commands and tests; review actual output before marking work complete.
7. **Failure cases:** Discuss edge cases, concurrency, security, performance and production failure modes.
8. **Interview readiness:** Summarize how an experienced engineer would explain the design and trade-offs.
9. **Documentation:** Update `PROJECT_PROGRESS.md` and any relevant API/architecture documentation.

Do not provide a large disconnected code dump. Explain important annotations, configuration and methods. When the actual source is needed, inspect the current repository file or ask for the smallest missing piece.

## 7. Definition of done for a feature

A feature is not complete merely because code has been suggested. Mark it complete only when the relevant items below are satisfied:

- Business requirement and acceptance criteria are clear.
- Design decisions and important alternatives are understood.
- Implementation exists in the repository.
- Relevant automated tests exist.
- Tests have been executed and results recorded, or the lack of execution is explicitly noted.
- Error and edge cases have been considered.
- API/event/database contracts are documented where applicable.
- Configuration and secrets are handled appropriately.
- `PROJECT_PROGRESS.md` is updated with file paths, decisions and the next task.

## 8. Suggested architecture evolution

The initial implementation should remain a modular Spring Boot application with clear separation between API, application/use-case, domain and infrastructure concerns. This is a starting direction, not a mandate to impose a pattern where it adds no value.

A possible future target is a set of independently deployable services for ticket management, customer management, agent/workforce management, notifications and AI assistance. The boundaries must be validated through domain modeling. Each service should own its data and expose explicit APIs/events. Kafka should be used for asynchronous business events; REST should remain available for queries or operations that require an immediate response.

## 9. Working conventions for the learning sessions

- The learner has substantial Java backend experience but wants thorough explanations of unfamiliar concepts, especially Kafka, database internals, distributed systems and system design.
- Teach at senior/Lead Developer depth without assuming every advanced concept is already known.
- Use practical examples from this customer-support platform and, where relevant, financial-services-style workloads.
- Explain why a design is chosen, not only how to write it.
- When the learner says `next`, continue to the next logical task in the current sequence; do not restart the topic.
- Do not repeat a completed lesson unless a concise refresher is needed.
- Do not mark a phase complete simply because a topic was discussed.
- Keep each response focused on one logical implementation task, with enough detail for genuine understanding.

## 10. Repository documentation maintenance

- `PROJECT_ROADMAP.md` describes the intended long-term plan and phase completion criteria.
- `PROJECT_PROGRESS.md` records the verified current state, completed work, evidence, open issues and the exact next task.
- Update the progress document after each meaningful session.
- Update this roadmap only when scope, sequencing or completion criteria materially change.
- Commit documentation updates together with relevant code changes when practical.

---

**Last roadmap review:** 2026-12-27  
**Current phase:** Phase 2 – Database and persistence (see `PROJECT_PROGRESS.md` for the exact checkpoint).
