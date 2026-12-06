# ADR-0015: Read wallet balance and history

## Status
Accepted

## Date
2026-11-13

## Owner
Multumescu project

## Context
Users need a place to view their credits and movements. Credit issuance and
spending rules are open.

## Decision
Expose an authenticated wallet read endpoint scoped to the session account.
Derive the balance from signed whole-credit entries and read it alongside the
paginated history in a single PostgreSQL snapshot. Send decimal strings to
preserve integer precision in browser clients. An empty history has balance zero.

## Consequences
Liquibase changeset 0013 creates an empty ledger table. A later decision will
define how entries are posted, including atomicity, idempotency, and spending
constraints. The additive table can remain in place when reverting the application.

## Supersedes
None

## Superseded by
None
