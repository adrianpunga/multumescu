# ADR-0022: Explain transactions and wallet provenance

## Status
Accepted

## Date
2026-11-18

## Owner
Multumescu project

## Context
Paid purchases and unpaid reservations shared the same presentation. Wallet history
stored amounts without business context. The approved product roadmap calls for
transaction details, understandable balances and recovery from stale cart items.

## Decision
Extend the existing reservation response with purchase-time price, creation time,
counterparty and existing conversation ID. A null price identifies an unpaid
reservation; zero identifies a zero-credit purchase. Expose participant-scoped
transaction detail at GET /api/v1/reservation-requests/{id}.

Add operation type, reference ID, listing ID and title to new wallet entries.
Use account/operation/reference uniqueness to prevent duplicate business entries.
Keep historical entries classified as LEGACY with unknown provenance.
References are logical identifiers rather than cascading foreign keys, so listing
or transaction removal cannot delete financial history.

Show available balance separately from incoming credits for accepted paid
purchases awaiting handover. Both are read within the same PostgreSQL snapshot.
The pending total is informational and cannot be spent.

Revalidate cart availability and current values before checkout. Ask the user to
accept changed values explicitly. Checkout remains the authoritative atomic
validation because availability can change after the preflight.

## Consequences
Changeset 0020 adds metadata and a partial unique index. Existing balances are
preserved. Historical reasons are not inferred. Old applications can still write
LEGACY entries through database defaults, so deployment should use one version
to keep new provenance complete.

Existing unpaid reservations remain readable. A missing or inaccessible
transaction returns 404. If an old reference points to a subsequently removed
listing or transaction, the wallet retains its title and amount while the linked
resource can be unavailable.

This decision adds presentation and audit context to ADR-0015/0016. It does not
change when the buyer is debited, seller is credited or buyer is refunded.
Recovery uses a forward fix after new metadata has been posted.

## Supersedes
None

## Superseded by
None

