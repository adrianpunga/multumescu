# ADR-0029: Provide instructions-only data deletion requests

## Status
Accepted

## Date
2026-12-06

## Owner
Multumescu project

## Context
Deletion requests are received and processed through the monitored contact mailbox.
The local email composer adds unnecessary form controls when the user is responsible
for writing and sending the request from their own email service.

## Decision
Keep the public data-deletion route, contact address and manual-processing
instructions. Remove the local message composer and its form controls. The plain
mailto link opens the user's email service without a prepared subject or body.
There is no application request submission, automatic receipt or deletion.

## Consequences
The page collects no request details. Users send requests independently, including
when they cannot authenticate. The mailbox owner retains responsibility for
monitoring and processing received requests. The existing identity checks and
retention review remain unchanged. No API, schema or runtime-setting change is
required. Deploy the frontend through the existing application image. Rollback
restores the prior UI without changing emails already received or account data.

## Supersedes
Only the local email-message composer in
[ADR-0027](adr-0027-email-data-deletion-requests.md). The manual mailbox workflow
and public legal pages in ADR-0028 remain unchanged.

## Superseded by
None
