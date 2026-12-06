# ADR-0019: Administer credit award rules

## Status
Accepted

## Date
2026-11-13

## Owner
Multumescu

## Context
Credit awards need to be adjustable during operation. The existing deployment
setting provides the initial publication amount.

## Decision
Store publication and welcome award settings in PostgreSQL. Grant administrator
access explicitly per account. Check access on every administrative request.
Record the actor and before/after values in the same transaction as each update.
Apply the welcome award only when account provisioning inserts a new account.

## Consequences
Changes affect future awards. Existing wallet entries remain intact.
Welcome awards start disabled. Existing accounts start without administrator
access. Operators can grant access to an explicitly selected local account with
`UPDATE multumescu.app_user SET administrator = true WHERE id = '<account-id>';`.
The API exposes the latest 50 changes and the database retains the full history.

## Supersedes
None

## Superseded by
None