package dev.ipath.multumescu.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/chat")
class ChatController {
    private final ChatMessages messages;
    private final ChatSocket socket;

    ChatController(ChatMessages messages, ChatSocket socket) {
        this.messages = messages;
        this.socket = socket;
    }

    record Text(@NotBlank @Size(max = 2000) String body) {}
    record ReadPosition(@Positive long messageId) {}
    record Sent(UUID conversationId, long messageId) {}
    record Page<T>(List<T> items, boolean more) {}

    @GetMapping
    Page<ChatMessages.Conversation> inbox(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page) {
        return page(messages.inbox(account(principal), page), 20);
    }

    record UnreadCount(long count) {}

    @GetMapping("/unread-count")
    UnreadCount unreadCount(Principal principal) {
        return new UnreadCount(messages.unreadCount(account(principal)));
    }

    @GetMapping("/listing/{id}")
    Optional<ChatMessages.Conversation> forListing(@PathVariable UUID id, Principal principal) {
        return messages.findForListing(id, account(principal));
    }

    @PostMapping("/listing/{id}")
    Sent question(@PathVariable UUID id, @Valid @RequestBody Text text, Principal principal) {
        return sent(messages.sendQuestion(id, account(principal), text.body().strip()));
    }

    @GetMapping("/{id}")
    ChatMessages.Conversation conversation(@PathVariable UUID id, Principal principal) {
        return messages.find(id, account(principal)).orElseThrow(ChatController::missing);
    }

    @GetMapping("/{id}/messages")
    Page<ChatMessages.Message> history(@PathVariable UUID id, Principal principal,
            @RequestParam(defaultValue = "9223372036854775807") @Positive long before) {
        conversation(id, principal);
        return page(messages.history(id, account(principal), before), 30);
    }

    @PostMapping("/{id}/messages")
    Sent reply(@PathVariable UUID id, @Valid @RequestBody Text text, Principal principal) {
        return sent(messages.reply(id, account(principal), text.body().strip()));
    }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void read(@PathVariable UUID id, @Valid @RequestBody ReadPosition position, Principal principal) {
        conversation(id, principal);
        messages.markRead(id, account(principal), position.messageId());
    }

    private Sent sent(Optional<ChatMessages.SentMessage> result) {
        var message = result.orElseThrow(ChatController::missing);
        socket.signal(message.recipient(), message.conversationId());
        return new Sent(message.conversationId(), message.messageId());
    }

    private static <T> Page<T> page(List<T> items, int size) {
        return new Page<>(items.stream().limit(size).toList(), items.size() > size);
    }

    private static UUID account(Principal principal) {
        return UUID.fromString(principal.getName());
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation or listing unavailable.");
    }
}
