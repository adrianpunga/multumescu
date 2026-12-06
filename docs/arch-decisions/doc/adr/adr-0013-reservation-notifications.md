# ADR-0013: Store in-app reservation notifications

## Status
Accepted

## Date
2026-11-13

## Owner
Multumescu project

## Context
Reservation participants need to see activity that occurs while they are away
from the request page.

## Decision
Persist in-app notifications in PostgreSQL in the transaction that changes the
reservation. Notify the other participant of creation, acceptance, decline,
cancellation, and receipt confirmation. Notify requesters whose pending requests
are declined automatically when another request is accepted.

Use the authenticated recipient to scope the inbox, unread count, and read
updates. Opening a notification marks it read and opens the corresponding request.
The account menu refreshes the unread count every 30 seconds and on window focus.

## Consequences
Apply Liquibase changeset 0011 with the application. Existing reservations
produce notifications on subsequent events. Reverting the application can leave
the additive table in place. Deleting a listing removes its requests and their
notifications. Email and push delivery are outside this decision.

## Supersedes
None

## Superseded by
None
