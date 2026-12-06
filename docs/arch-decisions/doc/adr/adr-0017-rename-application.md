# ADR-0017: Use a consistent Multumescu project baseline

## Status
Accepted

## Date
2026-11-13

## Owner
Multumescu project

## Context
The project needs consistent application identifiers and a reproducible database
baseline for its initial repository.

## Decision
Use Multumescu for project identifiers, configuration, Java packages and database
schema. Use credits for technical price fields. Initialize the schema directly
through the ordered Liquibase changesets.

## Consequences
The repository starts with a single initial commit. Existing development data
is transferred to a database initialized using this baseline after creating a
backup. The initial schema uses the same naming as the application.

## Supersedes
None

## Superseded by
None
