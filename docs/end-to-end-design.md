# Multumescu end-to-end design

## Status and scope

This document describes the **implemented application**, rather than a target
architecture. `IMPLEMENTED` means the concept has code and persistence or an
explicit read projection; it does not mean every business policy is final.
Diagrams use business names and representative fields, not literal Java class
signatures or a complete database dictionary. Persistence classes usually have
an `Entity` suffix; relationships are commonly represented by UUID fields.

The [original relational sketch](multumescu-schema.drawio) is an **archived
proposal**, not the current database schema. The [listing-only diagram](listing-schema.drawio)
is a historical partial snapshot. Neither should be used to generate migrations.
The current schema is defined by [Liquibase](../infrastructure/src/main/resources/db/changelog/db.changelog-master.yaml)
and its migrations through changeset 0022.

## Implemented domain model

### Accounts and catalog

```mermaid
classDiagram
    class AppUser {
        <<IMPLEMENTED>>
        UUID id
        String identityIssuer
        String identitySubject
        String identityEmail
        String contactEmail
        String firstName
        String lastName
        String phone
        String street
        String streetNumber
        String addressLocality
        boolean administrator
        boolean profileRewardAwarded
    }
    class EmailCredential {
        <<IMPLEMENTED>>
        String email
        UUID accountId
        String passwordHash
        long sessionVersion
        Instant verificationExpiresAt
        Instant resetExpiresAt
    }
    class Listing {
        <<IMPLEMENTED>>
        UUID id
        UUID ownerId
        String title
        String description
        String category
        ItemCondition condition
        long priceCredits
        String locality
        long version
        Instant createdAt
        Instant updatedAt
    }
    class ListingPhoto {
        <<IMPLEMENTED>>
        UUID id
        UUID listingId
        int position
    }
    class ListingFavorite {
        <<IMPLEMENTED>>
        UUID accountId
        UUID listingId
        Instant savedAt
    }
    AppUser "0..1" -- "0..1" EmailCredential : verified account
    AppUser "1" -- "0..*" Listing : owns
    Listing "1" *-- "0..8" ListingPhoto : displays
    AppUser "1" -- "0..*" ListingFavorite : saves
    Listing "1" -- "0..*" ListingFavorite : appears in
```

- Google accounts use the verified issuer/subject identity. Email registration
  first stores a pending credential; its account link is nullable until verification.
  The profile is part of `app_user`, not a separate profile table. Google and
  email identities are not automatically merged by matching contact addresses.
- Login identity email and editable, currently unverified contact email are
  separate. Publishing requires first name, last name and an effective contact
  email; phone/address are optional. The complete-profile bonus additionally
  requires phone, street, street number and locality and is awarded at most once.
- Category is stored as text, not a `Category` entity/table. New listing writes
  use `ListingPricePolicy`, defaulting to 0, 10, 50, 100 and 500 credits. Legacy
  nonnegative prices remain readable and purchasable; see ADR-0026.
- Photo metadata is in PostgreSQL; validated JPEG/PNG files and thumbnails are
  on the configured photo volume. Position zero is the cover. The API permits
  at most eight photos per listing.

### Purchases, wallet and notifications

```mermaid
classDiagram
    class AppUser {
        <<IMPLEMENTED>>
        UUID id
    }
    class Listing {
        <<IMPLEMENTED>>
        UUID id
        UUID ownerId
    }
    class ReservationRequest {
        <<IMPLEMENTED>>
        UUID id
        UUID listingId
        UUID requesterId
        Status status
        Long purchasePrice
        Instant createdAt
    }
    class WalletEntry {
        <<IMPLEMENTED>>
        UUID id
        UUID accountId
        long amount
        WalletOperation operation
        UUID referenceId
        UUID listingId
        String referenceTitle
        Instant createdAt
    }
    class WalletSummary {
        <<IMPLEMENTED_PROJECTION>>
        BigInteger balance
        BigInteger pendingIncoming
    }
    class ReservationNotification {
        <<IMPLEMENTED>>
        UUID id
        UUID requestId
        UUID recipientId
        Status event
        Boolean automatic
        Instant createdAt
        Instant readAt
    }
    AppUser "1" -- "0..*" ReservationRequest : requests or buys
    Listing "1" -- "0..*" ReservationRequest : request history
    AppUser "1" -- "0..*" WalletEntry : account movements
    AppUser "1" -- "1" WalletSummary : calculated view
    WalletSummary ..> WalletEntry : sums posted amounts
    WalletSummary ..> ReservationRequest : sums pending sales
    ReservationRequest "1" -- "0..*" ReservationNotification : generates
    AppUser "1" -- "0..*" ReservationNotification : receives
    WalletEntry ..> ReservationRequest : purchase sale refund reference
    WalletEntry ..> Listing : optional listing context
```

`ReservationRequest` is the persisted transaction model. Its seller is obtained
through the listing owner; it has no separate seller, reservation expiry, title
snapshot or optimistic-version field. The `Long purchasePrice` is **nullable**:

| Value | Meaning |
| --- | --- |
| `null` | Unpaid reservation request, retained for compatibility. |
| `0` | A checkout purchase of a free item, with receipt/cancellation lifecycle but no zero-amount wallet entries. |
| Positive | Purchase price fixed at checkout, independent of later listing-price edits. |

Checkout creates or promotes the buyer's request directly to `ACCEPTED`, without
seller approval. It locks the buyer account and listings in sorted ID order,
checks expected prices, ownership, availability and total balance, then debits
and creates purchases atomically. A conflict rolls back the entire cart checkout.
Other pending requests for those listings are declined automatically.

Only the buyer/requester confirms receipt (`ACCEPTED` to `DELIVERED`). Either
participant may cancel an accepted request. Receipt posts a positive `SALE` to
the seller; cancellation of a purchase posts a positive `REFUND` to the buyer.
The wallet contains `PUBLICATION_REWARD`, `WELCOME_REWARD`, `PROFILE_REWARD`,
`PURCHASE`, `SALE`, `REFUND` and historical `LEGACY` entries. Business references
are unique per account/operation/reference ID when a reference exists.

Available balance is the sum of posted signed entries. Seller pending incoming
is derived from accepted purchases; it is not spendable and is not a separate
held-credit account. Wallet listing/reference IDs are logical context references,
not foreign keys guaranteeing that their targets remain present.

Delivered listings disappear from catalog search. Deletion is blocked while an
accepted checkout purchase exists. Otherwise listing deletion cascades requests,
notifications, favorites and photo metadata; wallet entries remain. Do not assume
that all historical transaction-detail pages survive deletion. Chat retention
has a separate explicit guarantee below.

The cart persists in browser `localStorage`, scoped by account, across sign-out
and sign-in in that browser. It is not a server-side cart or a timed stock hold.
The UI checks items/prices before checkout; server validation is authoritative.

### Messaging and bonus administration

```mermaid
classDiagram
    class AppUser {
        <<IMPLEMENTED>>
        UUID id
    }
    class ChatConversation {
        <<IMPLEMENTED>>
        UUID id
        UUID listingId
        UUID ownerId
        UUID interestedUserId
        String snapshotTitle
        long snapshotPrice
        Instant createdAt
    }
    class ChatMessage {
        <<IMPLEMENTED>>
        long id
        UUID conversationId
        UUID senderId
        String body
        Instant createdAt
    }
    class ChatReadState {
        <<IMPLEMENTED>>
        UUID conversationId
        UUID accountId
        long lastReadMessageId
    }
    class CreditRules {
        <<IMPLEMENTED>>
        boolean singleton
        boolean publicationEnabled
        Integer publicationAmount
        boolean welcomeEnabled
        int welcomeAmount
        boolean profileEnabled
        int profileAmount
    }
    class CreditRuleChange {
        <<IMPLEMENTED>>
        long id
        UUID actorId
        OffsetDateTime changedAt
        String previousRules
        String newRules
    }
    AppUser "1" -- "0..*" ChatConversation : owner
    AppUser "1" -- "0..*" ChatConversation : interested user
    ChatConversation "1" *-- "0..*" ChatMessage : contains
    AppUser "1" -- "0..*" ChatMessage : sends
    ChatConversation "1" *-- "0..*" ChatReadState : participant read positions
    AppUser "1" -- "0..*" ChatReadState : reads
    AppUser "1" -- "0..*" CreditRuleChange : administrator actor
    CreditRules ..> CreditRuleChange : audited updates
```

Chat is private to the listing owner and one interested user. REST persists and
reads messages; WebSocket signals committed changes and clients recover missed
activity through REST. `listingId` is a logical reference after changeset 0021,
so conversation history survives deletion. Retained title/price are updated on
listing edits and remain after deletion; unavailable listings show a placeholder,
not a retained copy of removed photo files. Read positions advance monotonically.

The singleton credit rules configure publication, welcome and complete-profile
awards, with explicit administrator checks and before/after audit records.
Updates affect future awards, not already posted credits. Welcome awards are
configurable, not a promise of 500 credits for every new account. Listing price
options are separate deployment configuration, not these administrator rules.

## Implemented end-to-end sequences

### Email registration and publishing

```mermaid
sequenceDiagram
    actor Member
    participant UI as Responsive web UI
    participant API as Spring MVC API
    participant DB as PostgreSQL
    participant Mail as Brevo SMTP
    participant Media as Photo volume
    Member->>UI: Enter email and password
    UI->>API: POST /api/v1/auth/email/register with CSRF
    API->>DB: Store pending credential and token digest
    API->>Mail: Send single-use confirmation link
    Mail-->>Member: Confirmation email
    Member->>UI: Open confirmation link
    UI->>API: POST /api/v1/auth/email/verify
    API->>DB: Validate token and provision verified account
    Member->>UI: Sign in and complete publishing profile
    UI->>API: POST /api/v1/auth/email/login
    UI->>API: PUT /api/v1/profile
    Member->>UI: Publish an item
    UI->>API: POST /api/v1/listings
    API->>DB: Validate profile and price, save listing and configured publication award
    UI->>API: Upload photos in separate requests
    API->>Media: Store validated image and thumbnail
    API->>DB: Save photo metadata
```

Google OIDC remains an alternative to email registration, resolving the local
account by verified issuer/subject and requesting profile/email scopes. Email
confirmation and reset tokens are single-use, expire after 30 minutes and are
stored as digests. Recovery has request limits and invalidates earlier email
sessions after password reset. Configure the SMTP transport using
[email delivery](email-delivery.md).
A photo-upload failure does not roll back an already published listing; the UI
supports retrying uploads for that listing.

### Checkout, receipt or cancellation

```mermaid
sequenceDiagram
    actor Buyer
    actor Seller
    participant UI as Responsive web UI
    participant API as Spring MVC API
    participant DB as PostgreSQL
    Buyer->>UI: Add available items to local cart
    UI->>API: Read current items and availability
    Buyer->>UI: Confirm purchase
    UI->>API: POST /api/v1/reservation-requests/checkout with expected prices
    API->>DB: Lock buyer and listings, validate balance and availability
    alt Any item conflicts or balance is insufficient
        API-->>UI: Reject checkout, no partial purchase or debit
    else All items valid
        API->>DB: Atomically accept purchases, debit nonzero prices and notify sellers
        API-->>UI: Checkout completed
        Seller-->>Buyer: Physical handover arranged outside settlement
        alt Buyer confirms receipt
            UI->>API: PATCH /api/v1/reservation-requests/id with DELIVERED
            API->>DB: Mark delivered, credit seller and notify
        else Either participant cancels before delivery
            UI->>API: PATCH /api/v1/reservation-requests/id with CANCELLED
            API->>DB: Cancel, refund buyer and notify
        end
    end
```

A successful checkout prevents a second buyer from buying the same listing.
The separate unpaid-request API still supports `PENDING` to `ACCEPTED`/`DECLINED`;
it does not debit credits. There is no automatic expiration branch or dispute
resolution branch in the implemented settlement flow.

## API scope for the UI

| Area | Implemented now | Not implemented / future scope |
| --- | --- | --- |
| Account | Google OIDC; email registration, verification, login, reset; current account, CSRF, sign-out | Additional identity providers and verified contact-email change |
| Profile | Private profile editing, publishing eligibility, one-time configurable completion bonus | Delivery-provider integration |
| Catalog | CRUD, pagination, ETags, ownership, photos, search/filter/category navigation, allowed-price metadata | Proximity search |
| My listings / favorites | Private listing management and saved listings | Server-side cart synchronization |
| Cart / purchases | Account-scoped browser cart; atomic direct checkout; participant history/details; receipt and cancellation | Checkout stock-hold expiry, automated dispute resolution |
| Wallet | Available and pending-incoming totals, paginated provenance-aware history, awards, debit, sale and refund | Credit purchase, transfer/redemption and the original double-entry ledger proposal |
| Notifications | Participant activity inbox, actor context, unread count and mark-read | External push notifications |
| Chat | Listing-context inbox, private persisted messages, read state, WebSocket refresh, retained deleted-listing context | Typing indicator; multi-instance event distribution |
| Administration | Administrator-only publication/welcome/profile award rules and audit history | Broader moderation/dispute console |

See the [listing API](listing-api.md), [profile/authentication](account-profile.md),
[transactions and wallet](transactions-and-wallet.md), [reservation compatibility API](reservation-requests.md),
and [chat flow](chat-flow.md) for detailed contracts.

## Source and decision traceability

| Area | Primary source | Applicable decisions |
| --- | --- | --- |
| Accounts/profile | [AccountProfiles](../domain/src/main/java/dev/ipath/multumescu/account/AccountProfiles.java), [EmailSessionController](../exposition/src/main/java/dev/ipath/multumescu/account/api/EmailSessionController.java) | ADR-0006, ADR-0021, ADR-0025 |
| Catalog | [Listing](../domain/src/main/java/dev/ipath/multumescu/listing/domain/Listing.java), [ListingPricePolicy](../domain/src/main/java/dev/ipath/multumescu/listing/application/ListingPricePolicy.java) | ADR-0003, ADR-0004, ADR-0007, ADR-0009, ADR-0010, ADR-0026 |
| Checkout | [ReservationRequests](../domain/src/main/java/dev/ipath/multumescu/reservation/ReservationRequests.java), [PostgresReservationRequests](../infrastructure/src/main/java/dev/ipath/multumescu/reservation/PostgresReservationRequests.java) | ADR-0012, ADR-0016, ADR-0022 |
| Wallet/rules | [WalletReader](../domain/src/main/java/dev/ipath/multumescu/wallet/WalletReader.java), [CreditRuleSettings](../domain/src/main/java/dev/ipath/multumescu/wallet/CreditRuleSettings.java) | ADR-0015, ADR-0019, ADR-0022 |
| Notifications | [ReservationNotifications](../domain/src/main/java/dev/ipath/multumescu/reservation/ReservationNotifications.java) | ADR-0013, ADR-0014 |
| Chat | [ChatMessages](../domain/src/main/java/dev/ipath/multumescu/chat/ChatMessages.java) | ADR-0018, ADR-0023 |

The [ADR index](arch-decisions/README.md) records decision status separately.

## Verification

- Existing Cucumber features cover listing creation/validation and CRUD,
  pagination/sorting, conditional changes and deletion. They are not an end-to-end
  browser suite for the whole marketplace.
- Existing PostgreSQL HTTP tests cover listing ownership/CSRF, photos, favorites,
  checkout races and overspending, receipt/refund provenance, zero-price purchases,
  email verification/reset, profile rewards, recovery session revocation and
  retained chat/read state. Migration tests exercise upgrades and historical data.
Run the Maven verification and optional browser checks documented in the
[README](../README.md#verification) and [account guide](account-profile.md).
Actual email delivery, Google callbacks, two-account chat and handover should
also be verified against each deployment's configured external services.

## Remaining product decisions and future work

Already implemented: configurable publication/welcome/profile awards, zero-price
checkout, buyer-confirmed receipt, pre-delivery cancellation/refunds and fixed
listing write values.

Still separate future work: eligibility/abuse controls beyond current request
limits and concurrency protection; timed holds and inactivity policy; shipping
costs/provider integration; returns and contested handover/disputes; sponsorships;
credit purchase/transfer/redemption policy; proximity search; chat typing signals.
The old system-account/double-entry model remains an unadopted design option,
not a description of the current wallet.
