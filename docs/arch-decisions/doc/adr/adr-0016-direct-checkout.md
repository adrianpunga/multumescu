# ADR-0016: Buy listings directly with wallet credits

## Status
Accepted

## Date
2026-11-13

## Owner
Multumescu project

## Context
Buyers need to purchase available listings without awaiting seller approval.

## Decision
Award credits in the listing creation transaction. Configure the amount through
`multumescu.wallet.publication-reward` or `MULTUMESCU_WALLET_PUBLICATION_REWARD`.
The default is 10 and zero disables the reward.

The cart lives in the current browser tab. Checkout locks listings in ID order
and serializes concurrent debits per buyer. It validates expected prices,
availability and balance before creating accepted reservations and debiting
the wallet in one transaction. Any conflict rolls back the whole checkout.
Store each price on its reservation. Receipt credits the seller and cancellation
refunds the buyer. Keep existing unpaid reservations compatible.

## Consequences
Apply changeset 0014 with the application. Rewards apply to new listings and
price changes apply to future checkouts. Recover from checkout deployment errors
with a forward fix once paid reservations exist. Earlier application versions
cannot settle their wallet entries.

## Supersedes
None

## Superseded by
None
