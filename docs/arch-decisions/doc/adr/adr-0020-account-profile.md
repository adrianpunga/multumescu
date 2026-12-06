# ADR-0020: Account profiles and publishing eligibility

## Status
Superseded

## Date
2026-11-14

## Owner
Multumescu

## Context
Google and email accounts need common publishing requirements and a way to store contact details privately.

## Decision
Require first name, last name and identity email for listing publication. Phone and address are optional for publication. Award a configurable bonus once when the profile also includes phone, street, number and locality. Store the email supplied by the verified identity and display it read-only.

## Consequences
Existing Google members populate their identity email on a subsequent login. Contact and address details remain private. The database records the profile award in the transaction that updates the profile.

## Supersedes
None

## Superseded by
[ADR-0025](adr-0025-editable-contact-email.md)