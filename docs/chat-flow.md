# Listing chat

```mermaid
sequenceDiagram
    actor Buyer
    participant API as Spring Boot REST
    participant DB as PostgreSQL
    participant WS as WebSocket
    actor Owner
    Buyer->>API: Send first question from listing details
    API->>DB: Verify participants and save conversation and message
    DB-->>API: Commit
    API-->>Buyer: Return saved message
    API->>WS: Signal new message after commit
    WS-->>Owner: Refresh conversation
    Owner->>API: Fetch messages and acknowledge last displayed message
    Note over Owner,API: Reconnect and recover missed messages through REST
```


## Nice to have

- Show a transient typing indicator in the open conversation when the other participant is composing a message.

## Contextual messenger

The inbox includes a listing thumbnail, participant, latest message and activity
time. The conversation includes listing value and current availability.
GET /api/v1/chat/unread-count counts unread conversations across all pages.

Desktop presents a sidebar and thread. Mobile presents separate screens.
The message history scrolls independently of the composer. New messages follow
the bottom only while the user is already there; otherwise a new-message control
appears. Loading older history preserves scroll position. Read acknowledgments
are based on incoming messages intersecting the visible history area.

Changeset 0021 retains conversation title/value snapshots when listings are
removed. The listing UUID becomes a logical reference. Participants can continue
messaging, with unavailable status and a photo placeholder. Listing edits update
the retained snapshot. Original photo files follow the existing listing-photo
lifecycle.

## Acceptance checks

- Two accounts exchange messages, with listing photo/value/status visible.
- Desktop sidebar, narrow phone layout and open phone keyboard remain usable.
- Receive a message while at the bottom and while reading older messages.
- Load older messages without moving the currently visible text.
- Read/unread state changes only when the incoming message is displayed.
- More than 20 conversations still produce the correct global unread indicator.
- Delete a listing and continue the existing conversation using retained context.
- Disconnect/reconnect and verify persisted messages through REST.
