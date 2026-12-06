# ADR-0018: Private listing chat

## Status
Accepted

## Date
2026-11-13

## Owner
Multumescu project

## Context
People need to ask about a listing before buying and coordinate pickup afterward.

## Decision
The listing detail page opens a private conversation between the interested
account and the listing owner. Persist the first message and the conversation
atomically. Use REST for writes, paginated history and read positions. After
commit, send a WebSocket signal to the connected recipient. Refresh through
REST on receipt of a signal and after reconnecting. Authorize every operation
against the authenticated session and the conversation participants.

## Consequences
PostgreSQL is the source of message history. WebSocket delivery is best effort
and initially runs on a single application instance. Additional instances need
a way to route signals between them.

## Supersedes
None

## Superseded by
None
