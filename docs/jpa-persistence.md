# JPA persistence migration

The migration follows ADR-0001 and the module boundaries in ADR-0003. This refactoring preserves existing API contracts and business rules; it does not introduce a new architectural decision.

## Implemented persistence

Profiles, credit settings/audit, wallet reads/writes, favorites, notifications, reservation workflows and chat history/messages/read positions use JPA entity mappings and JPQL. Liquibase remains the schema owner.

Custom repositories receive a transaction-scoped EntityManager. Existing Spring Data repositories and Specifications remain in the catalog. JPA entities stay in infrastructure.

## Concurrency

- Profile completion locks the account before deciding whether to grant its one-time reward.
- Favorite insertion/removal locks the listing to serialize duplicate saves and coordinate with deletion. This trades some concurrency for a simple JPA implementation.
- Checkout locks the buyer account before reading its balance, then locks listings in UUID order. This replaces the PostgreSQL advisory lock. All line items, debits and notifications remain in one transaction.
- Reservation transitions lock the listing before loading mutable reservation state. Receipt/cancellation credit only after a permitted transition.
- Chat replies and read acknowledgments lock the conversation. Read positions only increase and reference a message in the same conversation.

Use a single-version application rollout for the change from advisory buyer locks to account row locks. Old and new checkout implementations use different locking mechanisms and must not process checkouts concurrently during a rolling deployment.

## Native SQL exceptions

Three atomic upserts remain, accessed through EntityManager:

1. Account provisioning returns the winning identity ID when concurrent first logins race, while preserving the one-time welcome award.
2. Email registration creates or replaces an unverified credential, and does not overwrite a verified account.
3. First chat message creates or obtains the unique conversation for a listing and interested member.

These are deliberate PostgreSQL-specific implementations. A JPA alternative requires coordinated parent locking or retrying a failed uniqueness insertion in a separate transaction. A plain find-then-save is insufficient. Revisit these exceptions if a concrete portability requirement justifies that complexity.

## Verification

Run Maven verify with JDK 25 and a Docker-compatible API. PostgreSQL integration tests use isolated containers with the production Liquibase changelog.

Coverage includes favorites and private ownership, notification read state, reservation lifecycle, concurrent buyers, same-buyer competing checkouts, concurrent profile completion, single-use email tokens, chat participation/history/read state and schema upgrade compatibility.

