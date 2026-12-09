<!--
Sync Impact Report:
- Version change: 0.0.0 (Template Scaffold) → 1.0.0 (Initial Ratification)
- List of modified principles:
  - [PRINCIPLE_1_NAME] → I. Didactic Layered Architecture & Strict Layer Boundaries
  - [PRINCIPLE_2_NAME] → II. DTO-Driven API Boundaries & Input Validation
  - [PRINCIPLE_3_NAME] → III. Explicit Constructor-Based Dependency Injection
  - [PRINCIPLE_4_NAME] → IV. Selective and Safe Lombok Usage
  - [PRINCIPLE_5_NAME] → V. Exclusive Properties-Based Spring Configuration
- Added sections:
  - Infrastructure & Containerization Standards
  - Phased Development & Delivery Gate
- Removed sections:
  - None
- Follow-up TODOs:
  - None
-->

# Locadora API Constitution

## Core Principles

### I. Didactic Layered Architecture & Strict Layer Boundaries
- The application MUST strictly adhere to a clear didactic layered structure composed of:
  - `model`: JPA domain entities defining persistence and database mapping.
  - `repository`: Spring Data repositories for data access interfaces.
  - `service`: Business logic, domain rules, orchestration, and transaction boundaries.
  - `dto`: Request and response data transfer contracts and validation schemas.
  - `controller`: REST endpoints handling HTTP request routing, input binding, and status codes.
  - `security`: Authentication, authorization, token filters, and security chain configuration.
- Controllers MUST NEVER access repositories directly; all data retrieval, persistence, and manipulation MUST pass through the `service` layer.
- All business rules and domain validations MUST reside exclusively within the `service` layer.
- *Rationale*: Guarantees high cohesion, low coupling, single responsibility per layer, and a clear educational architecture model for maintainability and testing.

### II. DTO-Driven API Boundaries & Input Validation
- Controllers MUST accept and return dedicated Data Transfer Objects (`dto`), NEVER expose or accept raw JPA entities (`model`).
- API inputs MUST be validated at the boundary using Bean Validation annotations (`@Valid`, `@NotNull`, `@NotBlank`, `@Size`, etc.) declared on DTOs.
- Entity-to-DTO and DTO-to-Entity conversions MUST occur within the service layer or dedicated mapping components, never implicitly or inside controllers.
- *Rationale*: Prevents mass-assignment vulnerabilities, avoids serialization cycles, shields client contracts from database schema refactoring, and ensures strict payload integrity.

### III. Explicit Constructor-Based Dependency Injection
- Field injection using `@Autowired` on private fields is STRICTLY FORBIDDEN.
- All Spring beans (controllers, services, components, filters) MUST declare dependencies as `private final` fields.
- Dependency injection MUST be fulfilled exclusively via explicit constructors or Lombok's `@RequiredArgsConstructor`.
- *Rationale*: Enforces component immutability, guarantees that beans are never instantiated in an incomplete state, and enables straightforward unit testing without reflection or Spring test container overhead.

### IV. Selective and Safe Lombok Usage
- Broad class-level annotations such as `@Data` MUST NOT be used on JPA entities (`model`).
- On JPA entities, Lombok usage MUST be selective: `@Getter`, `@Setter`, and `@NoArgsConstructor` (protected or public as required by JPA).
- Methods `equals`, `hashCode`, and `toString` on entities MUST NOT include lazily loaded associations or bidirectional relationships to prevent cyclic recursion and unexpected database queries.
- Java `record` types or selective Lombok annotations (`@Getter`, `@Builder`, `@Jacksonized`) SHOULD be preferred for DTOs.
- *Rationale*: Eliminates common JPA pitfalls including `StackOverflowError` in hash-based collections, `LazyInitializationException` during logging, and identity mutation in persistence contexts.

### V. Exclusive Properties-Based Spring Configuration
- Spring application configuration MUST be managed exclusively using `.properties` files (`application.properties` and profile-specific `application-{profile}.properties`).
- YAML configuration files (`.yml` or `.yaml`) are STRICTLY FORBIDDEN.
- Environment-specific settings and external secrets MUST use property placeholders with sensible defaults (e.g., `${DB_HOST:localhost}`).
- *Rationale*: Keeps configuration syntax unified, unambiguous, free from whitespace/indentation errors, and easy to maintain in pedagogical contexts.

## Infrastructure & Containerization Standards

- All application backing services (such as relational databases) and runtime components MUST be fully orchestratable via Docker Compose (`docker-compose.yml`).
- Container definitions MUST define appropriate environment variables matching `application.properties` configurations, specify volume persistence for databases, and include service healthchecks.
- Local developer workflow MUST allow spinning up the complete development environment with a single `docker compose up` invocation.
- *Rationale*: Ensures reproducible, environment-agnostic local setups without requiring manual database installations on host machines.

## Phased Development & Delivery Gate

- Development MUST proceed strictly by requested phase; agents and developers MUST NOT implement features outside the explicitly requested workflow step.
- Every phase MUST include automated verifications (e.g., compilation, unit tests, linters, or structural checks) before declaring completion.
- When a phase concludes, execution MUST halt and report results; subsequent phases require explicit user confirmation or follow-up invocation.
- *Rationale*: Prevents scope creep, controls cognitive load, and ensures every incremental deliverable is thoroughly verified before proceeding.

## Governance

- This Constitution constitutes the supreme architectural authority for `locadora-api`. All code, pull requests, automated agents, and design specifications MUST comply with these principles.
- Amendments to this Constitution require documentation of the rationale, approval by maintainers, and an appropriate semantic version increment:
  - **MAJOR**: Incompatible governance shifts, architectural departures, or principle removals.
  - **MINOR**: Addition of new principles, new quality gates, or material expansion of existing rules.
  - **PATCH**: Clarifications, non-semantic wording adjustments, and typo corrections.
- Compliance reviews MUST be performed during code review and agent execution gates. Complexity or deviations MUST be explicitly justified and documented.

**Version**: 1.0.0 | **Ratified**: 2026-11-29 | **Last Amended**: 2026-11-29
