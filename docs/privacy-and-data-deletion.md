# Privacy and data deletion

## Public contact and request workflow

The public `/#/data-deletion` route is available without authentication. The footer
links to it and to `multumescu@outlook.com`. No database migration or API permission
change is required: the route is rendered by the existing SPA.

The page provides instructions and a plain mailto contact link. It has no form,
message composer, request submission or delivery confirmation. Users write and
send their request directly from their email service. The mailbox is the request
register.
The mailbox owner must monitor it and retain an access-controlled record of receipt,
identity checks, decisions, response dates and execution evidence.

Verify the mailbox can receive external messages before deploying. A configured
outbound Brevo sender does not provide an inbound mailbox. Do not send passwords,
authentication tokens or identity-document copies in requests. Request only the
additional information needed to resolve reasonable identity doubts; an editable
profile contact address alone is not proof of account ownership.

Review and answer requests without undue delay, normally within one month. Any
applicable extension must be communicated within the first month with reasons.
A request is not an automatic deletion. Review pending purchases, refunds and
handover, retained conversations and wallet references before changing stored data.
Explain any justified exceptions to the requester. Do not execute a generic account
cascade: database relations alone do not define a safe erasure policy. Automated
erasure, an in-app queue and automatic acknowledgements are not implemented.

## Public privacy and cookie information

The public `/#/privacy` and `/#/cookies` routes use the existing SPA entry point.
They require no session, database migration or security matcher change. The shared
footer links to both pages, data deletion and the monitored contact address. The
authentication dialog also links to privacy and cookies and closes when a legal
page is opened. Link navigation moves focus to the legal heading and scrolls to
the page top.

The controller is Punga Adrian, acting as an individual, with contact address
multumescu@outlook.com. `privacyInformation.ts` supplies the shared identity,
contact address and displayed policy revision date. Update the date deliberately
when changing policy content. Never substitute a legal entity that does not exist.

The privacy page describes current purposes, required and optional data, public
listing content, participant-scoped activity, retention criteria, provider use and
rights. Public notices describe recipient categories rather than maintaining a
named provider inventory. Keep the actual service inventory and applicable
transfer arrangements available for access requests and operational review.
Changing a provider still requires checking purposes, data uses and international
transfers; generic wording does not remove that responsibility. Retention is manual; there is no automated inactive-account expiry or
erasure job. Keep actual retention practices, provider arrangements and legal
information aligned when changing hosting, email or authentication services.
The page is not evidence that every legal or operational obligation is fulfilled.

The cookies page distinguishes the application session cookie from the persistent,
account-specific localStorage cart. The browser cookie is a session cookie; the
server session idle timeout is 30 minutes. The cart has no programmed expiry and
survives logout. Google Fonts requests remain external; the policies disclose this.
There are no application analytics or marketing trackers or optional cookie
categories configured. Therefore the footer has no nonfunctional consent or cookie
preferences control. Review third-party runtime cookies separately when changing
Cloudflare/security settings. Add required opt-in controls before enabling any
future optional tracking, not after a user has already been tracked.

The responsive footer uses three columns on desktop and a single column on small
screens. Only implemented pages are linked; no subscriptions or safety-policy
placeholder links are exposed. Deployment uses the existing application image
build and preserves PostgreSQL, the photo volume and runtime env files. No data
migration is needed. Browser sessions may need reauthentication after app restart.

## Terms and conditions

The public `/#/terms` page reuses LegalPage and is linked from the footer,
related-information navigation and authentication dialog. Its independent revision
date is `termsDate` in privacyInformation.ts. The page describes the implemented
account, listing, credit, checkout, receipt, cancellation and support flows.

This addition does not introduce stored agreement acceptance, an acceptedAt field,
a terms-version API, a registration checkbox or a new backend precondition. Do not
claim evidence of versioned contractual acceptance from page visits or existing
account records. Implement such a workflow separately if required.

Keep configured values in application metadata rather than hardcoding bonus amounts
or listing tiers in terms. The current cart is not a stock hold; buyers are debited
at checkout, sellers credited on buyer-confirmed receipt, and cancellation before
receipt refunds the buyer. Do not publish unimplemented automatic refunds after
receipt, shipping integrations, dispute arbitration or 30-day listing erasure.
No fixed age threshold, credit-expiry or comprehensive moderation policy is added.
Legal applicability, complete operator disclosures and enforceability require their
own review; published information alone is not a compliance certification.

No new ADR is required: this adds static content and navigation using ADR-0028's
existing public SPA approach, with no change to domain contracts, persistence,
security or agreement enforcement. Existing historical ADRs remain unchanged.

## Verification

Build the frontend with its existing npm build script. Verify the public deletion
route as a signed-out user at desktop and mobile widths. The contact link must
point to the monitored mailbox with no prepared body. Confirm that there are no
form controls, API writes or delivery confirmations. If no email client is
configured, users can copy the visible contact address into their email service.
UI tests cannot prove actual mailbox receipt.

Run `node scripts/verify-privacy-ui.cjs` against a compiled `frontend/dist`.
Set `MULTUMESCU_PLAYWRIGHT` to the Playwright module path when it is not installed
in the repository. `MULTUMESCU_UI_DIST` and `MULTUMESCU_BROWSER_EXECUTABLE` can
select a different build directory and Chromium executable. The check mocks APIs,
uses synthetic data and does not send an email. It also checks the public legal
pages, footer links, identity, keyboard navigation and responsive layout.

To verify an existing deployment, set `MULTUMESCU_LIVE_URL` to its HTTPS origin
before running the same script. Live mode uses real read endpoints, navigates the
public pages and opens the authentication dialog without logging in. It does not prepare or send emails, and fails if an API write is observed. Set
`MULTUMESCU_UI_QA_OUTPUT` to an external output directory for screenshots.
