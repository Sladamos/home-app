# 0003. Ports and adapters inside modules

- Status: Accepted
- Date: 2026-11-29

## Context

In the books module the JPA entity is at the same time the domain model, the
validation target and the backup format. Business rules are Bean Validation
annotations on a mutable, anemic object, so every persistence change leaks into
the business logic and vice versa.

## Decision drivers

- Business rules expressed in plain, unit-testable code.
- Domain independent of frameworks.
- Replaceable infrastructure (H2 or PostgreSQL, local folder or object storage).

## Considered options

1. Layered architecture around JPA entities (current state, cleaned up).
2. Ports and adapters with a rich domain model.

## Decision

Refactored modules are split into four layers:

- `domain` – aggregates, value objects, domain services and ports. Plain Java.
- `application` – use cases. Owns transactions.
- `infrastructure` – adapters implementing the ports (persistence, storage).
- `api` – REST controllers and DTOs.

Dependencies point inwards only. The rule is verified by architecture tests.

Wiring with Spring:

- `domain` has no Spring annotations (verified by architecture tests). Domain
  services are registered with `@Bean` methods in an `infrastructure`
  configuration class.
- `application` services follow the Spring convention: `@Service` with
  constructor injection, `@Transactional` on the class.
- `infrastructure` adapters are `@Component` (or `@Repository`).
The activity module keeps its current structure until its own refactor.

## Consequences

### Positive
- Invalid domain states cannot be constructed.
- Domain logic is tested without a Spring context.
- Infrastructure can change without touching business rules.

### Negative / trade-offs
- More classes and explicit mapping between layers.
- Heavier than needed for simple CRUD; accepted, as books has real rules and the project is also a showcase.
