# Desktop test environment through Cloudflare Tunnel

Use an outbound Cloudflare Tunnel to expose the desktop test application over
HTTPS without opening router ingress. See [ADR-0024](arch-decisions/doc/adr/adr-0024-desktop-test-tunnel.md).

## Topology

Browser -> HTTPS tester.multumescu.ro -> Cloudflare -> outbound cloudflared
connection -> Windows loopback application port -> Podman application -> PostgreSQL.

Keep PostgreSQL and Jenkins private. Publish the application port on 127.0.0.1
only. Do not create router port forwarding. This is a desktop test environment:
Windows, Podman, the application and cloudflared must remain running. Sleep,
reboots and internet outages interrupt access.

## Desktop deployment layout

The current standalone application is multumescu-chat-local on
http://127.0.0.1:18082, with multumescu-postgres on loopback port 5433.
Inspect the existing mounts, network, environment and restart policies before
recreating standalone containers. Do not launch
a second Compose stack and assume it uses the existing database or photos.

Install the official Windows client at
%LOCALAPPDATA%\Multumescu\tools\cloudflared.exe and verify its checksum against
the official release metadata before use.

## Authorize the domain

1. Add multumescu.ro to Cloudflare DNS, preserving existing DNS records including
   email records. Configure the assigned nameservers at the domain registrar.
   This does not transfer domain registration.
2. Run cloudflared tunnel login and authorize the intended domain in the browser.
3. Create a named tunnel using cloudflared tunnel create multumescu-desktop.
   Keep its credentials JSON and the account certificate outside the repository.
4. Route only the test hostname using:
   cloudflared tunnel route dns multumescu-desktop tester.multumescu.ro.
   Inspect an existing DNS record before replacing it.

## Tunnel configuration

Create %USERPROFILE%\.cloudflared\multumescu.yml with the actual tunnel UUID
and absolute path to the credentials JSON:

```yaml
protocol: http2
tunnel: <tunnel-uuid>
credentials-file: C:/Users/<windows-user>/.cloudflared/<tunnel-uuid>.json
ingress:
  - hostname: tester.multumescu.ro
    service: http://127.0.0.1:18082
  - service: http_status:404
```

Validate with cloudflared tunnel --config <absolute-config-path> ingress validate.
Run with cloudflared tunnel --config <absolute-config-path> run.
Do not set httpHostHeader to localhost: OAuth and same-origin WebSocket checks
need the external hostname. No catch-all route should point to the application.

After validation, configure Windows startup for the current user with a hidden
process and an explicit configuration path. User logon startup requires a user
session; a Windows service can start before logon, but requires an administrator
and service-readable credentials. Podman startup must also be configured and
verified separately. A tunnel startup task alone does not start Podman.

## Application proxy configuration

Use the same-origin UI/API. For a Compose-managed stack merge compose.public.yaml
after compose.yaml and compose.app.yaml. Set MULTUMESCU_PORT=18082 and
MULTUMESCU_PUBLIC_URL=https://tester.multumescu.ro in the ignored .env file if
appropriate for that stack. Do not run this against the existing standalone
containers without explicitly preserving their actual volumes and network.

For a standalone container, preserve its configuration and add the environment
variables shown in compose.public.yaml. Secure cookies are required over the
external HTTPS URL. HTTP loopback login will then require a separate local setup.

Tomcat native forwarding reconstructs the HTTPS scheme for OAuth and uses
CF-Connecting-IP for authentication rate limits. Trust only the connector's
actual private/loopback peer. Retain Tomcat's private/loopback proxy defaults
unless inspection requires a narrower explicit expression; never trust all peers.
The origin must stay loopback-only because trusted local processes can supply
proxy headers. Cloudflare Access, if enabled for testers, is an additional
access layer and does not replace application authentication.

Register the exact Google authorized redirect URI:
https://tester.multumescu.ro/login/oauth2/code/google.
Keep any existing localhost callback separately for local testing.

Use strong administrator credentials before publishing. The local-test profile
also enables recovery-link logging when SMTP is missing: for external testing,
prefer google without local-test, leaving previously provisioned administrator
credentials in the database. Configure SMTP and the public URL before offering
email registration/reset to external testers. Do not promise working mail delivery
until an actual message and link have been tested.

## Verification and recovery

- Local home page and public catalog return 200.
- Public HTTPS serves the same catalog and photos as the existing local stack.
- OAuth redirect_uri uses the exact public HTTPS callback.
- Login sets a Secure, HttpOnly, SameSite=Lax session cookie.
- Authenticated writes still enforce CSRF and ownership.
- Chat connects with wss and updates between two signed-in browsers.
- Public IP rate limiting uses the visitor address rather than one shared
  connector IP; forged client headers must not override the Cloudflare value.
- If email is enabled, confirmation/reset links use the public domain.
- Repeat access after a Windows restart and after closing the terminal.

Keep database and photos backed up together. Stopping cloudflared disables public
access without deleting application data. Remove the test DNS route when retiring
the environment. Revert proxy/cookie environment settings when returning to
HTTP-only local testing.

References:
- https://developers.cloudflare.com/tunnel/concepts/
- https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/downloads/
- https://docs.spring.io/spring-boot/4.1/how-to/webserver.html

## Windows startup script

`scripts/start-desktop-tunnel.ps1` starts the configured Podman machine and the
`multumescu-postgres` and `multumescu-chat-local` containers, waits for the local
home page, and starts the tunnel connector. Its parameters select the machine,
client, tunnel configuration and log paths. The script does not create or
reconfigure containers; provision those first and preserve their persistent data.

Copy the script to `%LOCALAPPDATA%\Multumescu\deployment` and configure a Windows
logon task named `Multumescu Desktop Tunnel` to run it with PowerShell and
`-NoProfile -WindowStyle Hidden -File <absolute-script-path>`. Keep the script and
credentials readable by that task's user. Test startup after reboot and without
an open terminal; a logon task requires that user to log in.

The `protocol: http2` setting uses TCP for the connector and is appropriate when
outbound UDP/QUIC is unavailable. Diagnose local HTTP, container health, connector
logs and public DNS separately if the application is healthy locally but cannot
be reached over HTTPS.

## Email delivery

Configure SMTP, the verified sender and the public URL using
[email delivery](email-delivery.md). Never enable local recovery-link logging on
the public stack. Keep runtime env files and connector credentials outside Git,
with access limited to the user/service running the deployment.
