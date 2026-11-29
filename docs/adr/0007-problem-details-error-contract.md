# 0007. REST error contract based on Problem Details (RFC 9457)

- Status: Proposed
- Date: 2026-11-29

## Context

Controllers catch checked exceptions and return an empty `400` or `404`.
The client cannot tell which field is wrong or why an operation was rejected.

## Decision

All errors are returned as `application/problem+json` (Spring `ProblemDetail`),
produced by a single `@RestControllerAdvice` per module:

| Situation | Status | Extension members |
|-----------|--------|-------------------|
| Malformed input (Bean Validation on DTO) | 400 | `errors: [{field, code}]` |
| Resource not found | 404 | – |
| Business rule violated (domain exception) | 422 | `code` |
| Concurrent modification | 409 | – |

`code` and field `code` values are translation keys (e.g. `book.validation.title`).
Translation happens in the client. Domain exceptions are unchecked and carry a code.

## Consequences

### Positive
- One predictable error format for the Angular client.
- Controllers contain no try/catch.

### Negative / trade-offs
- Error codes become part of the public API and must be kept stable.
