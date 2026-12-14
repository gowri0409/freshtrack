package com.foodexpiry.dto;

import com.foodexpiry.entity.AlertType;
import com.foodexpiry.entity.NotificationChannelType;
import com.foodexpiry.entity.NotificationLog;

import java.time.Instant;
import java.util.List;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record NotificationResponse(Long id, Long foodItemId, String foodItemName,
                                       AlertType alertType, NotificationChannelType channel, Instant sentAt,
                                       int timesSent) {
        public static NotificationResponse from(NotificationLog n) {
            return new NotificationResponse(n.getId(), n.getFoodItem().getId(), n.getFoodItem().getName(),
                    n.getAlertType(), n.getChannel(), n.getSentAt(), Math.max(n.getTimesSent(), 1));
        }
    }

    /** Result of a notification run for one user. */
    public record NotificationRunResult(int alertsSent, List<String> channelsUsed, List<String> skipped) {}

    public record ChannelStatus(boolean emailConfigured) {}
}