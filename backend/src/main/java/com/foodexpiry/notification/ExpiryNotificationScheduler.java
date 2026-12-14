package com.foodexpiry.notification;

import com.foodexpiry.config.AppProperties;
import com.foodexpiry.entity.User;
import com.foodexpiry.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalTime;

/**
 * Runs the expiry check (hourly by default) for every user who has an alert channel switched on.
 * Each user's own reminder interval decides whether anything is actually re-sent.
 * Nothing is sent automatically during quiet hours.
 */
@Component
public class ExpiryNotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ExpiryNotificationScheduler.class);

    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AppProperties.Notifications config;
    private final Clock clock;

    public ExpiryNotificationScheduler(UserRepository userRepository, NotificationService notificationService,
                                       AppProperties properties, Clock clock) {
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.config = properties.notifications();
        this.clock = clock;
    }

    @Scheduled(cron = "${app.notifications.cron}")
    public void runScheduledCheck() {
        int hour = LocalTime.now(clock).getHour();
        if (config.isQuietAt(hour)) {
            log.debug("Quiet hours ({}:00-{}:00): skipping expiry check", config.quietStartHour(), config.quietEndHour());
            return;
        }
        int total = 0;
        for (User user : userRepository.findUsersWithNotificationsEnabled()) {
            try {
                // Each user runs in its own transaction so one failure does not stop the rest.
                total += notificationService.processUser(user.getId()).alertsSent();
            } catch (RuntimeException e) {
                log.error("Expiry check failed for user {}", user.getId(), e);
            }
        }
        if (total > 0) {
            log.info("Scheduled expiry check: {} alert(s) sent", total);
        }
    }
}