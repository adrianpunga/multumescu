# ADR-0030: Share application state between replicas

## Status
Accepted

## Date
2026-12-18

## Owner
Multumescu project

## Context
The application must support multiple Kubernetes replicas. Local HTTP sessions,
authentication limits, and WebSocket signals currently depend on a single process.
The deployment already shares listing photos through OCI File Storage.

## Decision
Store browser sessions using Spring Session JDBC. Keep the existing session
expiry and secure cookie settings. Share authentication rate limits through
transactional PostgreSQL counters using the existing keys, windows and limits.
Continue checking the credential version during HTTP and WebSocket access.

Publish committed chat insert and credential-version changes through PostgreSQL
notifications. Each replica subscribes on a dedicated connection and signals or
closes its own sockets. Keep participant-scoped REST history and the contextual
messenger behavior established by ADR-0023, including retained listing context.
Keep the credential, token, SMTP and proxy requirements established by ADR-0021.

## Consequences
Reconnecting clients reload history from PostgreSQL. Live notifications are best
effort, and the listener closes existing sockets on a detected disconnect so
clients reconnect. PostgreSQL remains the source of truth for messages.

Changeset 0023 adds session and rate-limit tables and notification triggers.
Existing in-memory sessions require a new sign-in at rollout. Use compatible
application versions across replicas. PostgreSQL availability is a separate
deployment decision.

## Supersedes
ADR-0021 and ADR-0023 for their single-instance runtime decisions.

## Superseded by
None
