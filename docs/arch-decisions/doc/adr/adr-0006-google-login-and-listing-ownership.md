# ADR-0006: Use Google sign-in and enforce listing ownership

## Status

Accepted

## Date

2026-11-11

## Owner

Multumescu project owner.

## Context

The MVP is a responsive web application for desktop and mobile browsers. The
project owner selected Google as the first sign-in provider, confirmed public
catalog reads and deferred moderation. There are no existing listings to assign.
A browser session fits the same-origin UI and API. A mobile bearer-token exchange
was considered when the client was understood to be native.

## Decision

Use Spring Security OAuth2 Login with Google OpenID Connect. Provision a local
account at first successful login. Identify it by the verified issuer and subject
and use its internal UUID for ownership. Facebook and email sign-in are deferred.

Use a server-side browser session with a Secure, HttpOnly, SameSite=Lax cookie
over HTTPS, session expiry, CSRF protection for writes and POST logout. Keep
OAuth configuration outside tracked secrets.

Allow anonymous listing reads. Require an account to create a listing and derive
its owner from the session. Limit updates and deletes to the owner, preserving
conditional writes. Photo upload from camera or gallery is a separate feature.

## Consequences

The first migration creates account storage. The ownership migration will add a
required listing foreign key and assumes an empty listing table. If a rollout
finds existing rows, resolve ownership explicitly before migrating. Roll out
the ownership constraint and write authorization together. Rolling back the
constraint would remove ownership information. Browser sessions require a
shared session strategy if deployment later uses multiple application instances.

Implementation affects domain, infrastructure and exposition.

## Supersedes

None. [ADR-0003](adr-0003-mvc-listing-api-and-module-boundaries.md) established the
initial catalog and anticipated a future trusted seller relationship.

## Superseded by

None.
