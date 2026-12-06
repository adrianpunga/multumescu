# ADR-0003: Build the listing API with Spring MVC and three Maven modules

## Status

Accepted

## Date

2026-11-10

## Owner

Multumescu project owner (individual name not recorded).

## Context

The user requested a complete layered REST CRUD API, including pagination,
validation, exception handling and PostgreSQL/JPA tests. They explicitly accepted
Spring MVC and selected three Maven modules. The earlier
single-module project had both MVC and Jersey starters but no HTTP contract.

Alternatives considered were Jersey versus Spring MVC and package-only layering
versus Maven-enforced module boundaries. MVC provides the selected Spring HTTP
integration; module boundaries allow the core to remain framework-independent.

## Decision

- `domain`: immutable listing model, invariants, use-case/repository ports,
  framework-independent service and pagination types. No Spring/JPA dependencies.
- `infrastructure`: JPA entities, PostgreSQL adapters, Liquibase resources, Spring
  wiring and a transactional decorator implementing the domain use-case port.
- `exposition`: executable Spring Boot application, MVC controllers, request and
  response records, Jakarta Validation and centralized ProblemDetail handling.
- Exposition depends on domain at compile time and infrastructure at runtime.
  It cannot compile production imports of infrastructure/JPA implementation types.
- Use `/api/v1/listings` for the initial catalog CRUD. Server-generated UUIDs,
  UTC timestamps and versions are read-only. Require exact numeric strong ETags
  through If-Match on PUT/DELETE; missing preconditions yield 428, stale versions 412.
- Paginate with bounded page/size, allowlisted sort fields and UUID tie-breaking.
  Report standard HTTP status codes and RFC 9457 problems with field errors.
- The initial Listing data contract is title, description, category, condition,
  nonnegative whole-number `priceCredits` and locality. Category is free text.
  This is an initial catalog representation, not approval of credit issuance or
  monetary equivalence. There is no business-value ceiling on listings.

## Consequences

There are separate domain and JPA representations plus explicit mapping. Spring
transactions surround complete use cases while core services stay plain Java.
Hibernate optimistic locking protects simultaneous writes in addition to the
client version check. Migrations remain at the same classpath location despite
moving into infrastructure, preserving Liquibase changeset identities.

The new `0002-create-listing` migration adds one table to the existing namespace.
Build from the root reactor; the executable JAR is now under exposition/target.
Reverting the API binary does not remove the table or recover deleted records.
Deployment must allow the additive migration; no production migration Job exists.

This API intentionally has no identity, ownership enforcement, photos, purchase,
wallet or reservation workflow. It is a local development catalog and must not be
exposed as a production marketplace until authentication/authorization and the
related product contracts are implemented. A future seller relation must derive
ownership from trusted identity rather than accepting an arbitrary owner field.

## Supersedes

None. ADR-0001 and ADR-0002 remain in force; this records new API/module decisions.

## Superseded by

[ADR-0026](adr-0026-fixed-listing-prices.md) supersedes only the unrestricted
listing-write pricing clause. All other decisions in this record remain accepted.
