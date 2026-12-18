# ADR-0023: Contextual messenger and retained conversation history

## Status
Superseded

## Date
2026-11-19

## Owner
Multumescu project

## Context
The approved UX review calls for an inbox with listing context, previews, accurate
unread indicators and a responsive conversation view. The owner explicitly chose
to preserve conversations when a listing is deleted.

## Decision
Expose listing value/status, latest-message preview/time and a global unread
conversation count through participant-scoped REST endpoints.
Keep WebSocket as a best-effort signal and PostgreSQL as the source of history.

Retain a title/value snapshot on each conversation and preserve the original
listing UUID as a logical reference. Remove only the listing-to-conversation
cascade. Continue enforcing conversation ownership through the stored owner and
interested account IDs. Update snapshots when the listing is edited.

Show unavailable status when the listing no longer exists. Existing participants
may continue the conversation. Hide the listing navigation in that state. Use an
image placeholder after the original listing photo has been removed.

On desktop, present the inbox alongside the thread. On phones, present separate
inbox/thread screens with a viewport-aware composer. Keep loaded messages while
refreshing, preserve position when loading older history and follow new messages
only when the reader is near the bottom.

Acknowledge incoming messages only when displayed within the visible conversation
area. Count unread conversations across every inbox page. Typing indication
remains an optional future improvement.

## Consequences
Changeset 0021 backfills snapshots for existing conversations and removes their
listing foreign key. Deploy one version at a time: older chat writers do not
supply the required snapshot columns. Use a forward fix after rollout; restoring
the old cascade could delete retained messages.

The snapshot preserves text/value context, not a separate copy of photo files.
This decision changes behavior for future listing deletion. Conversations already
deleted under the earlier cascade require an available backup to recover.

WebSocket signaling and password-reset close events retain their single-instance
constraint. Browser/mobile interaction tests remain distinct from PostgreSQL API
and migration tests.

## Supersedes
None

## Superseded by
ADR-0030

