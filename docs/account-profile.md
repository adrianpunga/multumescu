# Account authentication and profile

- Signed-out visitors open a sign-in or registration dialog from the account menu.
- Google sign-in and verified email registration expose the same private profile API; identities are not automatically merged.
- The initial profile email comes from verified Google email (openid/profile/email scopes) or verified registration. Members can edit a separate contact email without confirmation at this stage. This does not change login identity or password recovery.
- Publishing requires first name, last name and an effective contact email. Phone and address remain optional.
- A complete profile additionally includes phone, street, street number and locality. The profile bonus defaults to 10 credits, is configurable by administrators and can be awarded only once.
- Street and phone are private. Address information is available for future handover and delivery flows.

## Email delivery

Configure Spring Mail SMTP, MULTUMESCU_AUTH_SENDER and MULTUMESCU_AUTH_PUBLIC_URL.
The local-test profile writes test links to application logs when SMTP is absent.
Verification and password reset links expire after 30 minutes and can be used once.

## Recovery protections

Password reset revokes previous email-authenticated sessions on the next request
and closes existing local chat connections after commit. The user signs in again
with the new password.

Request limits are configured through multumescu.auth.limits.login-per-address,
login-per-ip, recovery-per-address, recovery-per-ip, window-seconds and
resend-seconds. The defaults are 10/100 login requests and 3/30 recovery requests
per address/IP in 900 seconds, with a 60-second resend cooldown. Limits count
attempts, including successful requests, and return HTTP 429 with a Romanian
message. They are local to one process and reset on restart.

If synchronous delivery fails, token replacement rolls back and an existing link
retains its previous validity period. Retry after the cooldown. Configure
spring.mail.properties.mail.smtp.connectiontimeout, timeout and writetimeout
with finite values. PostgreSQL stores token digests; production logs do not
contain recovery links.

## Contact email and identity

ADR-0025 and changeset 0022 separate `contact_email` from `identity_email`.
The profile uses a saved contact override when present and otherwise falls back
to the verified identity email. Subsequent Google sign-ins do not overwrite an
explicit contact override. Blank/invalid values are rejected, and updates are
scoped to the current account. Existing identity emails are preserved during
migration; `contact_email` initially remains null.

## Authentication dialog presentation

The account-menu entry opens a native, labelled dialog with the existing brand
mark, a welcome header, Conectare/Cont nou mode buttons, email/password fields,
password visibility, recovery, Google and visitor actions. The 460px maximum card
is centered, scrollable in short viewports and uses 44px minimum controls with
16px input text on phones. Native dialog focus/Escape behavior is retained.
Visitor access closes the dialog without changing the current listing/page.

Each opening remounts the form, clearing credentials and feedback. Mode changes
preserve the email but clear the password/visibility and are disabled while busy.
Successful login reconciles global account state even after closing; an opening
identifier prevents an old completion from closing a newer dialog.
Token fields are sent only for confirmation/reset, including when a token page
switches back to login. All writes retain the existing CSRF helper and API paths.

### Optional browser regression check

scripts/verify-auth-ui.cjs serves a compiled UI on loopback and intercepts API
requests with fixtures. It never submits credentials to a live server.
It requires Node and a separately installed Playwright package; it is separate
from Maven and the frontend build. By default it reads frontend/dist and launches
installed Windows Edge.

Set MULTUMESCU_PLAYWRIGHT to an absolute Playwright package directory when it is
not available through normal Node resolution. Optional MULTUMESCU_UI_DIST,
MULTUMESCU_BROWSER_EXECUTABLE and MULTUMESCU_UI_QA_OUTPUT override the compiled
bundle, browser executable and screenshot directory. Run node scripts/verify-auth-ui.cjs.
Screenshots default to the operating system temporary directory under
multumescu-auth-ui-qa.

## Responsive form layout

Publishing, profile editing, listing editing and photo uploads share contained
form controls. At widths up to 620px, listing fields use one column and primary
form actions fill the available width. Wider layouts retain the two-column
listing grid. Native file controls, labels and retry actions remain contained;
no horizontal overflow is hidden to mask sizing errors. Business rules and
field values are unchanged.

Run `node scripts/verify-mobile-forms-ui.cjs` against a compiled UI, with the same
Playwright and distribution environment variables described above. It uses only
API fixtures and checks form containment at 320, 375, 430, 768 and 1280px for
publishing, profile editing, listing editing and photo uploads. Screenshots are
written under the temporary `multumescu-mobile-form-qa` directory by default.

See [Brevo delivery setup](email-delivery.md) for configuration, deployment and delivery verification instructions.
