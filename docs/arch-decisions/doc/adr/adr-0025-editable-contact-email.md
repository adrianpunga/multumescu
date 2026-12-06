# ADR-0025: Separate editable contact email from authentication identity

## Status
Accepted

## Date
2026-11-20

## Owner
Multumescu project

## Context
The owner found that Google members could not publish because the read-only
profile email was empty. The Google client requested openid/profile without email.
The owner requested automatic Google email population and editable profile email,
with contact-address confirmation deferred until mail delivery is available.

## Decision
Request openid, profile and email for Google sign-in. Record only a verified
provider email as identity_email, preserving issuer/subject account identity.
Add a separate nullable contact_email to app_user. Profile responses expose the
contact override when present, otherwise the identity email. The profile form
requires a syntactically valid email and allows the signed-in owner to save it.
Further sign-ins update the provider identity email without overwriting an
explicitly selected contact address.

The editable address is an unverified contact detail. It does not change login,
Google linking, password recovery, permissions or account ownership. Do not link
accounts by the contact address or use it as a verified delivery destination.

Keep first name, last name and an effective email required for publication.
Keep the existing optional address/phone publication policy and the configurable,
one-time complete-profile award. Saving a new email cannot repeat that award.

## Consequences
Liquibase changeset 0022 adds a nullable contact column without guessing missing
identity data. Existing addresses remain visible through fallback. Existing Google
sessions without the email must sign out and sign in again to grant the new scope;
members can alternatively fill in their contact email manually.
Profile PUT now requires email alongside first/last name.

Deploy UI and API together. Email confirmation remains future work; the UI states
this explicitly. Existing verified password login/registration/reset rules are
unchanged. Rolling back the column loses contact overrides, so prefer a forward
fix and back up before any destructive rollback.

## Supersedes
[ADR-0020](adr-0020-account-profile.md). Publication and bonus requirements are
retained; the read-only identity-email presentation is replaced.

## Superseded by
None
