# ADR-0021: Protect account recovery and revoke password sessions

## Status
Superseded

## Date
2026-11-18

## Owner
Multumescu project

## Context
Password reset previously left authenticated sessions and chat connections valid.
Unbounded authentication attempts and SMTP failures also made recovery fragile.
The owner approved the recovery stage in the multidisciplinary plan.

## Decision
Increment a credential session version in the same transaction as password reset.
Save that version in email-authenticated HTTP sessions and validate it after Spring
Security loads the context. Reject stale sessions on their next request.
After reset commits, close existing local chat connections for the account.
Validate the session version when a WebSocket opens and before signaling it.

Apply configurable in-memory request limits per remote IP and normalized email.
Use a 15-minute window with initial login limits of 10 per email and 100 per IP,
recovery limits of 3 per email and 30 per IP, and a 60-second resend cooldown.
Verification and reset submissions are also limited by IP. Read the actual remote
address rather than trusting arbitrary forwarded headers.

Coordinate credential-token updates and synchronous link delivery in one database
transaction. Roll back the token change when delivery fails. Send links only when
the credential operation applies. Keep normal success responses uniform.
Use a separate delivery adapter and a domain port for orchestration.

## Consequences
Changeset 0019 adds the credential version with a zero default. Deploy one app
version at a time because older code does not check revoked sessions.
Rollback to older code would remove the revocation guarantee.

HTTP revocation adds a database lookup for email-session requests. A request
already authorized before reset may finish. WebSocket close events and rate
limits currently operate within the single application instance.

Rate-limit counters reset on application restart and require shared storage
before a multi-instance deployment. Configure trusted proxy handling deliberately
before using client IP limits behind a reverse proxy.

Synchronous SMTP briefly holds the credential transaction. Use finite SMTP
timeouts. A message accepted by SMTP followed by database commit failure can
still produce an unusable link; the user can request another link. An outbox is
deferred until automatic durable delivery retries are required.

## Supersedes
None

## Superseded by
ADR-0030

