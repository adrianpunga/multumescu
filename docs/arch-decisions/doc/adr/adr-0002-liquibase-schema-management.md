# ADR-0002: Manage schema with Spring Boot Liquibase

## Status

Accepted

## Date

2026-11-10

Recorded: 2026-11-10. Decision date: 2026-11-10.

## Owner

Not recorded in the original decision.

## Context

Multumescu needs reproducible schema evolution before business entities are added.
An ordered YAML changelog with SQL files provides explicit schema evolution.
Multumescu already includes the Spring Boot Liquibase starter.

### Decision drivers

- Version changes alongside application code and fail visibly on migration errors.
- Reuse the useful YAML/SQL organization without copying CDI startup mechanics.
- Avoid competing schema-generation mechanisms.
- Verify repeated execution against the production database engine.

### Considered options

- Spring Boot Liquibase with YAML changesets and plain SQL: existing dependency
  and familiar explicit migration organization.
- A custom Liquibase startup initializer: unnecessary duplicate Boot lifecycle work.
- Hibernate-generated DDL: convenient locally but not the chosen evolution history.
- Another migration engine: no demonstrated benefit justifying a replacement now.

## Decision

Use Spring Boot's Liquibase startup integration, ordered YAML includes and SQL
files. Liquibase owns schema changes; Hibernate validates mappings and basic SQL
initialization stays disabled. Application objects belong in `multumescu`, tracking
tables in `public`. The user accepted the proposed foundation and requested its
implementation. Distributed changesets remain stable; evolution uses new records.

## Consequences

SQL must qualify the application schema. Migration failures block startup.
Rollback declarations do not restore deleted data. Demo data and unresolved credit
issuance rules stay outside the production changelog. Separate production migration
roles/jobs and operational recovery remain future deployment work.

## Supersedes

None

## Superseded by

None
