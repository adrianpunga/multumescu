# ADR-0012: Confirm reservation handover

## Status
Accepted

## Date
2026-11-12

## Owner
Multumescu project

## Context
An accepted request reserves an item for pickup. The requester needs to confirm
receipt and other users need to see that the item has already been handed over.

## Decision
Carry forward the reservation workflow and listing-row locking from ADR-0011.
Only the requester can move an accepted request to the terminal DELIVERED state.
Either participant can cancel before delivery. The PostgreSQL partial unique
index covers both accepted and delivered requests, and request creation checks
both states while holding the listing lock. The API exposes delivery through
reservation availability and the frontend displays the item as delivered.

## Consequences
Apply Liquibase changeset 0010 with the new application. The migration preserves
existing requests. Once delivery has been recorded, recovery requires a
forward fix or restoring a pre-deployment backup. Older application versions
cannot read the new status. Handover records receipt only. Credit movements,
notifications and shipping remain separate decisions.

## Supersedes
[ADR-0011](adr-0011-listing-reservation-requests.md)

## Superseded by
None
