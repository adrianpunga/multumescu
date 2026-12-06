# ADR-0011: Store reservation requests per listing

## Status
Superseded

## Date
2026-11-12

## Owner
Multumescu project

## Context
Authenticated users need to request pickup of listings and owners need to decide
which requests to accept. Multiple users can request the same listing concurrently.

## Decision
Store requests separately from listings. Each requester can have one pending
request per listing. Owners can accept or decline pending requests. Accepting one
request declines the other pending requests. Requesters can cancel their pending
requests, and either participant can cancel an accepted reservation.

Expose requests to their participants through Spring MVC. Use a framework-independent
port in domain and a PostgreSQL adapter in infrastructure. The adapter locks the
listing row while creating or changing a request and uses partial unique indexes
to enforce the pending and accepted limits. JDBC expresses the PostgreSQL
locking and conditional writes directly.

## Consequences
The additive Liquibase migration creates an empty request table. Deploy the
migration with the application. Rolling back the migration drops reservation
data, so preserve the table if reverting only the application. Deleting a listing
removes its requests. Handover, expiration, notifications and credit movements
require separate decisions.

## Supersedes
None

## Superseded by
[ADR-0012](adr-0012-confirm-reservation-handover.md)
