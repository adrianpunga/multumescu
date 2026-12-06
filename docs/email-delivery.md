# Transactional email delivery with Brevo

Account registration and password recovery use Spring Mail to send single-use
links. [Account authentication](account-profile.md) describes token lifetime,
session revocation and request limits.

## Prerequisites

- A Brevo account with transactional sending enabled.
- Access to DNS for the sending domain.
- The public HTTPS URL of the application.
- A dedicated SMTP key, stored in a deployment secret or an untracked env file.

## Authenticate the sending domain

1. In Brevo, open **Settings > Senders, domains, IPs > Domains** and add the domain.
2. Select manual DNS setup and copy the records generated for that account/domain.
3. Inspect existing DNS records before adding anything. Preserve unrelated records
   and existing email policies; do not create multiple SPF or DMARC records.
4. Add the verification TXT and DKIM CNAME records. In Cloudflare, DKIM records
   must use **DNS only**, not the HTTP proxy.
5. Configure DMARC for the domain. A monitoring-only example is `v=DMARC1; p=none`.
   Add a reporting address only when aggregate reports should go to that recipient.
6. Use **Verify records** and **Authenticate domain** in Brevo.
7. Add a transactional sender such as `Multumescu <noreply@multumescu.ro>` and
   confirm its status is **Verified**.

Use the actual DNS values shown in Brevo, rather than copying another account's
verification code. A branded tracking subdomain is not required for confirmation
and password-reset messages. Sender verification does not create an inbox or MX
routing; configure inbound email separately if replies must be received.

## Configure the application

Copy `.env.example` to an untracked deployment env file and replace the SMTP
placeholders with the login and key shown under **Settings > SMTP & API**.
The SMTP key is distinct from the Brevo account password and an API key.

```dotenv
SPRING_MAIL_HOST=smtp-relay.brevo.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=<brevo-smtp-login>
SPRING_MAIL_PASSWORD=<brevo-smtp-key>
SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true
SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true
SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_REQUIRED=true
SPRING_MAIL_PROPERTIES_MAIL_SMTP_SSL_CHECKSERVERIDENTITY=true
MULTUMESCU_AUTH_SENDER=noreply@multumescu.ro
MULTUMESCU_AUTH_PUBLIC_URL=https://tester.multumescu.ro
MULTUMESCU_PUBLIC_URL=https://tester.multumescu.ro
```

Set the sender to a verified address and both URLs to the actual browser-facing
HTTPS origin. The application adds `/#/auth/confirm/<token>` or
`/#/auth/reset/<token>`. The public Compose overlay derives
`MULTUMESCU_AUTH_PUBLIC_URL` from `MULTUMESCU_PUBLIC_URL`, so configure the latter
when using that overlay. Keep `local-test` disabled in public environments.

`compose.app.yaml` explicitly forwards the SMTP variables. Spring Boot does not
read a local `.env` file automatically outside Compose; a standalone process or
container needs those environment variables passed explicitly. The application
sets 5-second connect/read/write timeouts. Never enable mail debug logging with
real credentials or record SMTP keys or verification links in Git.

## Deploy

For a new Compose-managed stack, configure the database password and other
required settings from the [README](../README.md), then run:

```sh
docker compose --env-file .env -f compose.yaml -f compose.app.yaml config --quiet
docker compose --env-file .env -f compose.yaml -f compose.app.yaml up -d --build
```

For the [public tunnel](desktop-tunnel.md), include `-f compose.public.yaml` in
both commands. An existing standalone deployment must retain its database,
network, volumes, ports and other environment settings. Do not start a fresh
Compose project expecting it to reuse different standalone volumes automatically.

An optional Windows secret-file location is
`%LOCALAPPDATA%\Multumescu\deployment\brevo-smtp.env`, restricted to the service
or current user. For standalone Podman, pass it after the main runtime env file
when recreating the application container so its SMTP values take precedence.
Restarting an existing container does not update its environment variables.
Keep the existing application image if only delivery settings changed.

## Verify delivery

1. Check that the application and public catalog are reachable after restart.
2. Validate SMTP connectivity, authenticated STARTTLS and server identity from the
   application host/network without sending a message.
3. Register a test account from the UI using a mailbox available to the tester.
4. Confirm receipt, check the sender and HTTPS link, activate the account and sign in.
5. Request a password reset; verify receipt, single-use behavior and the new login.
6. Check invalid/expired links and transport failures using isolated tests.

Successful DNS or SMTP authentication alone does not establish inbox delivery.
Use [the existing test commands](../README.md#verification) for API, PostgreSQL
and Cucumber coverage. Do not print full Compose configuration when it contains
resolved secrets; use `config --quiet` for syntax validation.

## Troubleshooting and rotation

- HTTP 503 during registration/recovery: check SMTP configuration, sender status,
  provider sending restrictions and outbound access to port 587. Do not expose
  credentials or disable TLS verification while diagnosing the failure.
- No message in the inbox: inspect Brevo delivery events and the recipient's spam
  folder. SMTP acceptance and final mailbox delivery are separate outcomes.
- Incorrect link hostname: correct the public URL and recreate the container.
- Expired key: generate a replacement, update the deployment secret, recreate the
  app and repeat delivery verification before retiring the old key.
- Respect the expiry and inactivity rules displayed for the key in Brevo. Monitor
  delivery failures and schedule rotation before the selected expiry.

Keep database backups and photo-volume backups unchanged by mail configuration
updates. SMTP rollback restores the previous env file and recreates the app;
never roll back by deleting account data or disabling email verification.
