# ADR-0004: Retain the listing transaction decorator for the MVP

## Status

Accepted

## Date

2026-11-11

## Owner

Multumescu project owner (individual name not recorded).

## Context

ADR-0003 established the listing API and its three Maven modules. During the MVP
design review, the project owner considered simplifying the call path by injecting
`ListingService` directly into the controller. Annotating that service with Spring's
`@Transactional` would put a Spring dependency in `domain`.

## Decision

Retain the current implementation for the MVP. The controller calls
`ListingUseCases` from `domain`. In `infrastructure`, `TransactionalListingService`
implements that contract and delegates business operations to `ListingService`.
Spring applies read-only transactions to queries and write transactions to
mutations at the decorator.

## Consequences

- Each write has a transaction boundary around the complete use case. An update
  reads the listing, checks the expected version and saves within that boundary.
  JPA optimistic locking protects against concurrent writes.
- The domain service remains plain Java and its rules can be unit tested without
  a Spring context. The controller depends on the domain contract, and
  infrastructure supplies the transactional implementation at runtime.
- Persistence exception translation stays in infrastructure. The HTTP layer maps
  the resulting application exceptions to the API error contract.
- The interface and decorator add a delegation step to trace. The project owner
  accepted that cost for the MVP because the alternatives would change the module
  dependency or move transaction orchestration into the domain service.

Existing code and migration paths already implement the decision. The PostgreSQL
HTTP integration suite includes a concurrent update test.
[TransactionalListingService](../../../../infrastructure/src/main/java/dev/ipath/multumescu/listing/TransactionalListingService.java)
· [ListingApiIT](../../../../exposition/src/test/java/dev/ipath/multumescu/listing/ListingApiIT.java#L149)

## Supersedes

None. This records the MVP decision to retain the transaction design established
in [ADR-0003](adr-0003-mvc-listing-api-and-module-boundaries.md).

## Superseded by

None.
