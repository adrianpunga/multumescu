# ADR-0001: Use JPA with PostgreSQL

## Status

Accepted

## Date

2026-11-10

Recorded: 2026-11-10. Decision date: 2026-11-10.

## Owner

Not recorded in the original decision.

## Context

Multumescu needs a persistence foundation for a used-item marketplace with internal
credits. Persistence must integrate with Spring Boot and support transactional
storage and realistic database integration tests.

### Decision drivers

- Integrate naturally with the newly created Spring Boot project.
- Support transactional persistence and database-enforced integrity.
- Keep local development and realistic database tests manageable.
- Preserve room for PostgreSQL partial indexes and text search when justified.

### Considered options

- JPA with MySQL: suitable for transactional storage and a comparable local setup.
- JPA with PostgreSQL: native PostgreSQL capabilities with a similar local setup.
- Direct JDBC: explicit SQL control, but not the user's selected persistence model.

## Decision

Use Spring Data JPA with Hibernate and PostgreSQL. The user explicitly chose JPA
and accepted the PostgreSQL proposal after discussing operational/resource costs.
The current local and test image is PostgreSQL 18.6; this is not a policy to freeze
all future patch updates. Dependency versions follow the Spring Boot parent.

## Consequences

Mappings and native SQL must agree with PostgreSQL. Database-specific indexes and
search may require explicit SQL. Realistic integration tests need a compatible
container engine. Resource estimates are starting estimates, not capacity guarantees.
This choice does not approve the proposed business schema or whole-number credits.

## Supersedes

None

## Superseded by

None
