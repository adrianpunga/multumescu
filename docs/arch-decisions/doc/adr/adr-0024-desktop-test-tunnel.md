# ADR-0024: Publish the desktop test environment through Cloudflare Tunnel

## Status
Accepted

## Date
2026-11-20

## Owner
Multumescu project

## Context
The owner chose the existing Windows desktop and Podman environment after cloud
capacity constraints and an unavailable Raspberry Pi. External browser testing
needs a stable domain, HTTPS and working Google login and WebSocket chat.
Alternatives were a paid VPS and router port forwarding with a public address.

## Decision
Use an outbound Cloudflare Tunnel from Windows to the existing loopback-only
application. Use test.multumescu.ro as the external hostname after domain
authorization and DNS setup. Preserve the single application and PostgreSQL
deployment, database and photo volumes. Keep database and CI endpoints private.

Enable opt-in native Tomcat forwarded-header handling for the tunnel deployment,
using Cloudflare's visitor IP header and trusted private/loopback proxy peers.
Require secure session cookies and an explicit public URL for email links.
Register the public Google OAuth callback. Keep connector credentials outside Git.

## Consequences
No router ingress or fixed public IP is required. Desktop power, internet,
Podman and tunnel uptime determine availability. ARM support and cloud migration
remain separate future work. Existing standalone containers must not be replaced
with a fresh Compose stack that uses different volumes.

Authorization in Cloudflare, DNS activation, container proxy settings and public
two-account checks are rollout steps, not completed by adding configuration files.
Strong administrator credentials and deliberate SMTP/local-profile settings are
required before external testing. Start-up automation must cover both Podman
and the connector, and be tested after reboot.

Back up PostgreSQL and photo files together. Stopping the connector or removing
the DNS route rolls back public exposure without deleting data. Local HTTP login
needs the local cookie settings restored if public HTTPS settings are reverted.

## Supersedes
None

## Superseded by
None
