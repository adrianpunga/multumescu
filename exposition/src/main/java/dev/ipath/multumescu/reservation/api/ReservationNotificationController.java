package dev.ipath.multumescu.reservation.api;

import dev.ipath.multumescu.reservation.ReservationNotifications;
import dev.ipath.multumescu.reservation.ReservationNotifications.Notification;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/notifications")
public class ReservationNotificationController {
    private final ReservationNotifications notifications;

    public ReservationNotificationController(ReservationNotifications notifications) {
        this.notifications = notifications;
    }

    public record NotificationPage(List<Notification> content, boolean last) {}
    public record UnreadCount(long count) {}

    @GetMapping
    public ResponseEntity<NotificationPage> list(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page) {
        var items = notifications.list(recipient(principal), page);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new NotificationPage(items.stream().limit(20).toList(), items.size() <= 20));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCount> unreadCount(Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new UnreadCount(notifications.unreadCount(recipient(principal))));
    }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable UUID id, Principal principal) {
        if (!notifications.markRead(recipient(principal), id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found.");
        }
    }

    private static UUID recipient(Principal principal) {
        return UUID.fromString(principal.getName());
    }
}
