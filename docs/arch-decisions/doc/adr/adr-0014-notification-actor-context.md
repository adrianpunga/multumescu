# ADR-0014: Show the actor in reservation notifications

## Status
Accepted

## Date
2026-11-13

## Owner
Multumescu project

## Context
Recipients need to distinguish the people behind reservation activity.

## Decision
Capture the optional display name from the authenticated Google profile at
sign-in. Resolve the other reservation participant when reading a personal
notification. Expose only the display name and participant role to the
authenticated recipient. Record whether a decline was automatic so the
interface can describe it without attributing it to a person.

## Consequences
Apply changeset 0012 before the updated application. Existing accounts gain a
display name on a subsequent Google sign-in. Legacy declines use a generic
message. The additive columns can remain when reverting the application.

## Supersedes
None

## Superseded by
None
