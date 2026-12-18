# Architectural decisions

Use the [ADR template](doc/adr-template.md) for each architectural decision.
Include Status, Date, Owner, Context, Decision, Consequences, Supersedes and
Superseded by. Keep identifiers stable and use the next sequential ID.

Preserve historical decision intent. A changed accepted decision needs a new ADR
with reciprocal supersession links. Keep implementation details, environment
configuration, deployment procedures and test commands in the relevant technical
guides; do not append session logs or conversational evidence to ADRs.

## Decision index

| ID | Decision | Status | Recorded |
| --- | --- | --- | --- |
| [0001](doc/adr/adr-0001-jpa-and-postgresql.md) | Use JPA with PostgreSQL | Accepted | 2026-11-10 |
| [0002](doc/adr/adr-0002-liquibase-schema-management.md) | Manage schema with Spring Boot Liquibase | Accepted | 2026-11-10 |
| [0003](doc/adr/adr-0003-mvc-listing-api-and-module-boundaries.md) | Spring MVC listing API in three Maven modules | Accepted | 2026-11-10 |
| [0004](doc/adr/adr-0004-retain-listing-transaction-decorator.md) | Retain the listing transaction decorator for the MVP | Accepted | 2026-11-11 |
| [0005](doc/adr/adr-0005-use-listing-creation-as-endpoint-reference.md) | Use listing creation as the endpoint reference | Proposed | 2026-11-11 |
| [0006](doc/adr/adr-0006-google-login-and-listing-ownership.md) | Google sign-in and listing ownership | Accepted | 2026-11-11 |
| [0007](doc/adr/adr-0007-store-listing-photos-on-local-volume.md) | Store listing photos on a configurable local volume | Accepted | 2026-11-11 |
| [0008](doc/adr/adr-0008-serve-react-frontend-with-spring-boot.md) | Serve the React frontend with Spring Boot | Accepted | 2026-11-11 |
| [0009](doc/adr/adr-0009-catalog-search-and-category-compatibility.md) | Normalize catalog search and preserve category compatibility | Accepted | 2026-11-11 |
| [0010](doc/adr/adr-0010-store-favorites-per-account.md) | Store favorites per account | Accepted | 2026-11-11 |
| [0011](doc/adr/adr-0011-listing-reservation-requests.md) | Store reservation requests per listing | Superseded | 2026-11-12 |
| [0012](doc/adr/adr-0012-confirm-reservation-handover.md) | Confirm reservation handover | Accepted | 2026-11-12 |
| [0013](doc/adr/adr-0013-reservation-notifications.md) | Store in-app reservation notifications | Accepted | 2026-11-13 |
| [0014](doc/adr/adr-0014-notification-actor-context.md) | Show the actor in reservation notifications | Accepted | 2026-11-13 |
| [0015](doc/adr/adr-0015-read-wallet-balance-and-history.md) | Read wallet balance and history | Accepted | 2026-11-13 |
| [0016](doc/adr/adr-0016-direct-checkout.md) | Buy listings directly with wallet credits | Accepted | 2026-11-13 |
| [0017](doc/adr/adr-0017-rename-application.md) | Rename the application to Multumescu | Accepted | 2026-11-13 |
| [0018](doc/adr/adr-0018-private-listing-chat.md) | Private listing chat | Accepted | 2026-11-13 |

| [0019](doc/adr/adr-0019-administer-credit-rules.md) | Administer credit award rules | Accepted | 2026-11-13 |

| [0020](doc/adr/adr-0020-account-profile.md) | Account profiles and publishing eligibility | Superseded | 2026-11-14 |

| [0021](doc/adr/adr-0021-account-recovery-protection.md) | Protect account recovery and revoke password sessions | Superseded | 2026-11-18 |

| [0022](doc/adr/adr-0022-transaction-context-and-wallet-provenance.md) | Explain transactions and wallet provenance | Accepted | 2026-11-18 |

| [0023](doc/adr/adr-0023-contextual-messenger-and-retained-history.md) | Contextual messenger and retained conversation history | Superseded | 2026-11-19 |

| [0024](doc/adr/adr-0024-desktop-test-tunnel.md) | Publish the desktop test environment through Cloudflare Tunnel | Accepted | 2026-11-20 |

| [0025](doc/adr/adr-0025-editable-contact-email.md) | Separate editable contact email from authentication identity | Accepted | 2026-11-20 |

| [0026](doc/adr/adr-0026-fixed-listing-prices.md) | Use configurable fixed values for listing writes | Accepted | 2026-11-20 |

| [0027](doc/adr/adr-0027-email-data-deletion-requests.md) | Receive data deletion requests through a monitored mailbox | Accepted | 2026-12-06 |

| [0028](doc/adr/adr-0028-public-privacy-and-cookie-pages.md) | Publish privacy and cookie information through the shared footer | Accepted | 2026-12-06 |

| [0029](doc/adr/adr-0029-instructions-only-data-deletion.md) | Provide instructions-only data deletion requests | Accepted | 2026-12-06 |
| [0030](doc/adr/adr-0030-share-application-state-between-replicas.md) | Share application state between replicas | Accepted | 2026-12-18 |

Next available ID is 0031.

## Implementation baseline and remaining questions

The [current end-to-end model](../end-to-end-design.md) is reconciled with code.
Configurable publication/welcome/profile awards, direct checkout, zero-price
purchases, buyer-confirmed receipt, cancellation/refunds and fixed listing write
values are implemented under the accepted decisions above. Do not describe those
entire areas as pending initial design.

Remaining questions include:

- Timed stock holds, inactivity handling, returns and disputed handover.
- Credit purchase/transfer/redemption, sponsorship and additional abuse controls.
- Additional identity providers, verified contact-email change and moderation.
- Production hosting, database roles, backups and migration-job execution.

The original relational diagram is an archived proposal. Its system-account,
paired-journal and dispute model is not implemented. Implementation evidence is
separate from decision acceptance: ADR-0005 remains Proposed until explicitly accepted.
