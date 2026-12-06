# ADR-0026: Use configurable fixed values for listing writes

## Status
Accepted

## Date
2026-11-20

## Owner
Multumescu project

## Context
The owner approved replacing unrestricted numeric price fields with the values
0, 10, 50, 100 and 500 credits, matching the catalog's exact-value filters.
The owner requested UI, backend and architecture expert review. Existing listings
include values such as 20; their prices must not be changed automatically.

## Decision
Use one immutable ListingPricePolicy in domain, configured by Spring infrastructure.
Default values are 0, 10, 50, 100, 500. The deployment property
multumescu.listing.allowed-prices (environment MULTUMESCU_LISTING_ALLOWED_PRICES)
configures the list. Require nonempty, unique, nonnegative safe integer values and
zero; sort the defensive copy for deterministic presentation. Invalid configuration
fails startup. Configuration changes require an application restart.

Inject the policy into ListingService. Enforce membership on create and update,
after ownership/version checks for updates. Keep nonnegative model/database
invariants without tier membership constraints so historical values remain readable.
Return HTTP 400 RFC 9457 problems with a priceCredits field violation for rejected
values and no persisted listing or publication award.

Expose the same list anonymously at GET /api/v1/listing-price-options with no-store.
Publish/edit forms use a required native dropdown without a default selection.
Display zero as free. Exact-price filter chips consume the same endpoint.
Keep the existing arbitrary numeric min/max search API.

Keep legacy prices unchanged and purchasable until editing. A full update requires
an allowed value, including when only other text fields were changed. Explain
this in the edit form. Preserve form drafts on metadata retries. The backend
rejects stale options and the UI reloads them on a policy validation error.
Photo-only operations and upload retries do not require repricing.

## Consequences
No database migration or bulk price rewrite is needed. Existing purchases, wallet
history and checkout expectations retain their agreed amounts. Deploy UI and API
together. An old client sending unsupported values receives 400.

Rollback restores the previous write behavior without changing stored data.
Changing the configured list may leave newly historical values; they remain
readable and purchasable but require an allowed replacement on later editing.

## Supersedes
Only the unrestricted nonnegative listing-write pricing clause in
[ADR-0003](adr-0003-mvc-listing-api-and-module-boundaries.md).
Its MVC, module, DTO, pagination, ownership direction and ETag decisions remain
in force. The original broad product positioning is not an item-value moderation rule.

## Superseded by
None
