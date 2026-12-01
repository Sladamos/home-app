# 0010. Code-first OpenAPI contract kept in the repository

- Status: Accepted
- Date: 2026-12-01

## Context

OpenAPI is a standard, machine-readable description of an HTTP API: every
path, method, request and response body, status code and error format, as one
JSON document. Tools read it to show the API in a browser (Swagger UI) and to
generate client code, so the Angular client (ADR-0005) does not hand-write
types or URLs.

The document can be written by hand first (design-first) or produced from the
controllers (code-first). Whichever way, an API change must be visible and
deliberate, because it can break the client.

## Decision drivers

- One developer; the controllers are the single source of truth.
- API changes must show up in pull request diffs.
- The generated Angular client needs stable, readable operation names.

## Considered options

1. Design-first: hand-written `openapi.yaml`, server interfaces generated
   from it.
2. Code-first with springdoc, the produced document committed as a snapshot
   and checked by a test.
3. Code-first without a snapshot.

## Decision

We use option 2.

- springdoc builds the document from the controllers and serves it at
  `/v3/api-docs`, with Swagger UI at `/swagger-ui.html`.
- Each module commits its contract, e.g. `home-app-books/openapi/books-api.json`.
  `OpenApiContractTest` fails when the served document differs from it; after
  reviewing the change it is refreshed with `-Dopenapi.update=true`.
- Controller method names are the operation ids of the generated client, so
  they name the action and the module's thing (`putBook`, `changeBookCopy`,
  `bookCoverThumbnail`, `downloadBookBackup`).
- Every endpoint of a module lives under `/api/<module>`, and its controllers
  and tags carry the module's name (`BookCoverController`, tag `Book covers`),
  so new modules never collide on paths, operation ids or generated names.
- Errors are documented as `ProblemDetail` (400, 404, 422).

## Consequences

### Positive
- The contract is reviewed like code; accidental API changes fail the build.
- The Angular client is generated from the committed file without a running
  backend.

### Negative / trade-offs
- A dependency on springdoc, which must follow Spring Boot releases.
- Some documentation lives in annotations (`@Tag`, `@ApiResponse`).

### Follow-ups
- Generate the Angular client from the committed contract (stage 7).
