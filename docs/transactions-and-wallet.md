# Transactions and wallet

The account menu opens the transaction/reservation list. Each row identifies a
paid purchase or unpaid reservation and links to its detail page. The detail
page shows the listing, value fixed at purchase, participant, time, status and
available next actions. An existing chat is linked when present; buyers can
start one from the listing context.

Receipt confirmation explains that the seller receives the purchase value.
Cancellation explains the refund. Zero-credit purchases remain distinguishable
from unpaid reservations and do not create zero-amount ledger entries.

Wallet operation types are PUBLICATION_REWARD, PROFILE_REWARD, WELCOME_REWARD,
PURCHASE, SALE and REFUND. Existing entries use LEGACY. Values are sent as
decimal strings. New entries carry a logical business reference and, where
applicable, the listing ID and title. The uniqueness key is account, operation
and reference ID.

Available balance includes posted signed entries. Pending incoming value sums
accepted paid purchases for the seller; it is not included in spendable credits.
Receipt transfers that value into a SALE entry. Cancellation removes it from
pending and posts a REFUND to the buyer.

The cart offers an explicit product check and repeats it before checkout.
Changed prices require acceptance. Unavailable items can be removed. The
backend still validates prices, availability and balance atomically.

## Verification

Use two accounts to purchase an item, inspect both detail pages and wallets,
confirm receipt and verify the sale entry. Repeat with cancellation and verify
the buyer refund. Check a zero-credit object, a changed price and a deleted or
already-purchased cart item. Unauthorized accounts must receive 404 for another
participant's transaction.

PostgreSQL integration coverage verifies provenance, pending totals, receipt,
refunds, repeated transitions, zero-credit behavior and legacy ledger migration.

