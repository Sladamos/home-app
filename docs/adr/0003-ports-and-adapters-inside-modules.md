# 0003. Ports and adapters inside modules

- Status: Accepted
- Date: 2026-11-29

## Context

In the books module the JPA entity (`BookEntity`) is at the same time the domain
model, the validation target, and the backup serialization format. Business rules
are expressed as Bean Validation annotations, and services operate on a mutable,
anemic object. Any change in persistence leaks into the domain and vice versa.

## Decision drivers

- Business rules expressed in code that is easy to read and test.
- Domain independent of frameworks (Spring, JPA, Jackson).
- Replaceable infrastructure (H2/PostgreSQL, local folder/object storage).

## Considered options

1. Layered architecture around JPA entities (current state, cleaned up).
2. Ports and adapters (hexagonal) with a rich domain model.

## Decision

Each refactored module is split into packages:

- `domain` – aggregates, value objects, domain services, domain events, ports
  (e.g. `BookRepository`, `CoverStorage`). Plain Java only.
- `application` – use cases (command handlers) and queries. Owns transactions.
- `infrastructure` – adapters: JPA entities and repositories, file/object storage.
- `api` – REST controllers, request/response DTOs, error mapping.

Dependencies point inwards: `api` and `infrastructure` depend on `application`
and `domain`, never the other way round. The rule is verified with ArchUnit.
Each boundary has exactly one mapper (e.g. `BookApiMapper`, `BookPersistenceMapper`).

Validation is split into two levels:

- input format (missing field, wrong type) – Bean Validation on request DTOs, HTTP 400,
- business invariants – enforced by value objects and aggregates, HTTP 422.

## Consequences

### Positive
- Invalid domain states are impossible to construct (e.g. `Borrowed` always has a borrower).
- Domain logic is unit-tested without a Spring context.
- Persistence can change without touching business rules.

### Negative / trade-offs
- More classes and explicit mapping code.
- Overkill for trivial CRUD; we accept it as the module is also a learning and showcase project.
