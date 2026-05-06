package com.nearjobs.notification.web;

import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.common.web.ApiResponse;
import com.nearjobs.common.web.PageResponse;
import com.nearjobs.notification.dto.NotificationResponse;
import com.nearjobs.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("${nearjobs.api.base-path}/notifications")
@Tag(name = "Notifications", description = "List, count and mark-read for the calling user.")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notifications;
    private final CurrentUser currentUser;

    public NotificationController(final NotificationService notifications, final CurrentUser currentUser) {
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "List notifications, optionally filtered to unread.")
    public PageResponse<NotificationResponse> list(
            @RequestParam(value = "unread", defaultValue = "false") final boolean onlyUnread,
            @RequestParam(value = "page",   defaultValue = "0")     final int page,
            @RequestParam(value = "size",   defaultValue = "20")    final int size) {
        return PageResponse.of(notifications.list(currentUser.requireId(), onlyUnread, page, size));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Number of unread notifications for the caller.")
    public ApiResponse<Map<String, Long>> unreadCount() {
        return ApiResponse.ok(Map.of("count", notifications.unreadCount(currentUser.requireId())));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Mark a single notification as read.")
    public ApiResponse<Void> markRead(@PathVariable final UUID id) {
        notifications.markRead(currentUser.requireId(), id);
        return ApiResponse.message("Marked read");
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all unread notifications for the caller as read.")
    public ApiResponse<Map<String, Integer>> markAllRead() {
        final int n = notifications.markAllRead(currentUser.requireId());
        return ApiResponse.ok(Map.of("updated", n));
    }
}
