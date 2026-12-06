# Listing reservation requests

This document describes the retained unpaid-request compatibility flow. The main
UI purchase flow uses direct checkout and immediately creates an accepted purchase,
without seller approval; see [transactions and wallet](transactions-and-wallet.md)
and the [current end-to-end model](end-to-end-design.md).

Authenticated users can open **Cererile mele** to see sent and received requests.
The listing owner decides whether to accept or decline a pending request.
After pickup, the requester uses **Confirmă primirea** to mark the listing as
**Predat**. Either participant can cancel an accepted reservation before confirmation.
A delivered reservation is terminal and blocks new requests for the listing.
The public catalog excludes delivered listings before filtering totals and
pagination are calculated. Owners and reservation participants retain access
through their listings and request history.

| Method | Path | Request |
| --- | --- | --- |
| POST | `/api/v1/reservation-requests` | JSON with `listingId` |
| GET | `/api/v1/reservation-requests?page=0` | Returns up to 20 requests with `content` and `last` |
| PATCH | `/api/v1/reservation-requests/{id}` | JSON with `status` set to `ACCEPTED`, `DECLINED`, `CANCELLED`, or `DELIVERED` |
| GET | `/api/v1/reservation-requests/availability?listingIds=...` | Returns availability flags, including `reserved` and `delivered` |

Writes require the session's CSRF token and return 204 on success. The API returns
409 when the listing is already reserved or delivered, a pending request already exists for
the requester, or the current state prevents the action.

See [ADR-0012](arch-decisions/doc/adr/adr-0012-confirm-reservation-handover.md)
for the transition rules and PostgreSQL constraints.

## In-app notifications

The header shows a notification bell beside the account menu for signed-in users.
The bell indicates unread activity. Opening an inbox entry marks it read
and opens the matching request. Notifications are generated for new activity
from the time changeset 0011 is deployed.

| Method | Path | Response |
| --- | --- | --- |
| GET | `/api/v1/notifications?page=0` | Up to 20 notifications and a `last` flag |
| GET | `/api/v1/notifications/unread-count` | JSON with the recipient's `count` |
| PUT | `/api/v1/notifications/{id}/read` | 204 on success, including repeated calls, or 404 for an unknown or inaccessible ID |

To open a specific request, use `GET /api/v1/reservation-requests?requestId=<uuid>`.
The result is scoped to the current participant.

Personal notifications display the other participant's Google profile name
when available and use their role otherwise. Automatic declines have a separate
message. Older declines use a generic message because their origin is unknown.
