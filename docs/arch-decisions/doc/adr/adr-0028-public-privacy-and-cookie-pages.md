# ADR-0028: Publish privacy and cookie information through the shared footer

## Status
Accepted

## Date
2026-12-06

## Owner
Multumescu project

## Context
The platform needs accessible privacy and browser-storage information alongside
the existing mailbox deletion workflow. The controller identity is now confirmed.
The responsive interface should expose these pages consistently, including before
registration, without adding APIs for static content or nonfunctional legal links.

## Decision
Publish public hash routes /privacy and /cookies alongside /data-deletion. Identify
Punga Adrian as controller and multumescu@outlook.com as contact. Keep shared
identity and revision metadata in one frontend module. Provide shared footer
navigation and links from the authentication dialog. Use the existing SPA origin
and security entry point; no new API or database entity is required.

Describe actual application behavior: server-session authentication, the persistent
account-specific local cart, external fonts and identity/infrastructure/mail
providers, manual retention and deletion review. Do not invent automatic expiry,
optional trackers, cookie preferences, subscriptions or other absent features.

## Consequences
The policy is now public rather than an unmounted draft. Content must be maintained
when data uses, runtime storage or service providers change. No statement of legal
compliance follows merely from publishing information. The mailbox workflow remains
manual, with no automatic delivery receipt, request queue or erasure job.

Deploy the frontend with the existing application image. Preserve the PostgreSQL
container and photo storage; there is no schema change. Verify signed-out routes,
auth-dialog navigation and mobile/footer geometry before deployment. Rollback uses
the previous app image and does not remove requests already received by email.

## Supersedes
Only the unmounted privacy-policy clause in
[ADR-0027](adr-0027-email-data-deletion-requests.md). Its manual mailbox workflow
and non-destructive request handling remain unchanged.

## Superseded by
None
