# ADR-0010: Store favorites per account

## Status

Accepted

## Date

2026-11-11

## Owner

Multumescu project owner.

## Context

Signed-in users need a private list of saved listings across sessions and devices.

## Decision

Store favorites in PostgreSQL, keyed by account ID and listing ID. Derive the
account ID from the authenticated session. Expose idempotent PUT and DELETE
operations and a paginated list ordered by the most recent save.

## Consequences

A duplicate save preserves the original save timestamp. Deleting an account or
listing cascades to its favorite records. Rolling back migration 0008 drops saved
favorites.

## Supersedes

None.

## Superseded by

None.
