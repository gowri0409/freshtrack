package com.foodexpiry.controller;

import com.foodexpiry.dto.NotificationDtos.*;
import com.foodexpiry.notification.NotificationService;
import com.foodexpiry.security.AppUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Alerts already sent to you, newest first")
    public List<NotificationResponse> history(@AuthenticationPrincipal AppUserDetails user,
                                              @RequestParam(defaultValue = "50") int limit) {
        return notificationService.history(user.getId(), Math.min(Math.max(limit, 1), 200));
    }

    @GetMapping("/channels")
    @Operation(summary = "Which alert channels the server is configured to send on")
    public ChannelStatus channels() {
        return notificationService.channelStatus();
    }

    @PostMapping("/check")
    @Operation(summary = "Run the expiry check for yourself now, instead of waiting for the schedule")
    public NotificationRunResult checkNow(@AuthenticationPrincipal AppUserDetails user) {
        return notificationService.processUser(user.getId());
    }
}
