# ADR-0005: Use listing creation as the endpoint reference

## Status

Proposed

## Date

2026-11-11

## Owner

Multumescu project owner.

## Context

The project needs one completed HTTP operation that can guide future endpoints.
Listing creation exercises request validation, application rules, transaction
management, persistence and the HTTP response. Existing HTTP integration tests
exercise CRUD and concurrent updates. A focused MVC test and a repository
round-trip test help identify which boundary failed. Gherkin scenarios make
representative client outcomes reviewable.

## Decision

Use [listing creation](../../../listing-api.md#endpoint-reference) as the
reference. Follow ADR-0003 for module dependencies and ADR-0004 for the
transaction boundary. Keep request and response records with explicit conversions.
Validate the HTTP shape in exposition, enforce model invariants in domain, and
keep storage constraints in PostgreSQL.

Use plain JUnit for domain behavior, MockMvc for the MVC contract and a PostgreSQL
integration test for the repository adapter. Run selected Cucumber scenarios
through a real HTTP server and disposable PostgreSQL under Maven Failsafe.

## Consequences

Unit and MVC tests run with `mvnw.cmd test`. Integration and acceptance coverage
requires a Docker-compatible API and runs with `mvnw.cmd verify`. The Cucumber
runner uses the CLI from a JUnit test and reports individual scenarios separately
in XML. Choose Gherkin examples that describe client outcomes and use focused tests
for detailed boundary cases. Adoption as the project reference requires review
and a successful integration run.

## Supersedes

None.

## Superseded by

None.
