# ADR-0027: Receive data deletion requests through a monitored mailbox

## Status
Accepted

## Date
2026-12-06

## Owner
Multumescu project

## Context
Users need a real contact route for privacy and data deletion requests, including
when they cannot authenticate. The project has selected a dedicated Outlook
mailbox. Account deletion intersects with purchases, wallet history and retained
private conversations. The actual controller identity has not been finalized.

## Decision
Provide public deletion instructions and a local email-message composer addressed
to multumescu@outlook.com. Keep request receipt and review in the monitored mailbox.
Do not report delivery from the browser or perform automatic destructive changes.
Prepare the privacy policy as unmounted source content until controller identity
and required disclosures are complete. Do not publish a placeholder legal entity.

## Consequences
No database migration or new authenticated API is needed. The mailbox operator
must process requests, check identity proportionately, record decisions and meet
applicable response deadlines. Email-client availability is outside application
control, so provide selectable message text and the destination address as fallback.
An in-app queue and automatic erasure require separate implementation and policy.
Deploying the frontend exposes the deletion page but not the privacy draft.
Rollback removes navigation and the page without altering account data or received
mail. Existing retention decisions remain unchanged pending an erasure policy.

## Supersedes
None

## Superseded by
[ADR-0028](adr-0028-public-privacy-and-cookie-pages.md) supersedes only the
unmounted-policy clause. The mailbox request workflow remains accepted.

[ADR-0029](adr-0029-instructions-only-data-deletion.md) supersedes only the local
email-message composer. Public instructions and manual mailbox processing remain.
