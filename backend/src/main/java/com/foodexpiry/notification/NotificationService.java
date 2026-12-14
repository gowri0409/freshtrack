package com.foodexpiry.notification;

import com.foodexpiry.dto.NotificationDtos.*;
import com.foodexpiry.entity.*;
import com.foodexpiry.repository.FoodItemRepository;
import com.foodexpiry.repository.NotificationLogRepository;
import com.foodexpiry.repository.UserRepository;
import com.foodexpiry.service.ExpiryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Finds items a user should be alerted about and sends one digest per channel.
 * <p>
 * Each (item, alert type, channel) has one {@link NotificationLog} row. The first alert
 * creates it. After that the alert is repeated only when the user has reminders on
 * ({@code reminderIntervalHours > 0}) and that much time has passed since the last one.
 * Reminders stop once the item is marked used/wasted (it is no longer ACTIVE).
 * An item moving from "expiring soon" to "expired" always gets a new alert.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    /**
     * The hourly job can run a few seconds earlier, relative to the last send, than a whole hour;
     * without slack, an "every hour" reminder would only go out every 2 hours.
     */
    private static final Duration SCHEDULE_SLACK = Duration.ofMinutes(5);

    private final List<NotificationSender> senders;
    private final FoodItemRepository foodItemRepository;
    private final NotificationLogRepository logRepository;
    private final UserRepository userRepository;
    private final ExpiryService expiryService;
    private final Clock clock;

    public NotificationService(List<NotificationSender> senders, FoodItemRepository foodItemRepository,
                               NotificationLogRepository logRepository, UserRepository userRepository,
                               ExpiryService expiryService, Clock clock) {
        this.senders = senders;
        this.foodItemRepository = foodItemRepository;
        this.logRepository = logRepository;
        this.userRepository = userRepository;
        this.expiryService = expiryService;
        this.clock = clock;
    }

    @Transactional
    public NotificationRunResult processUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        Instant now = clock.instant();
        List<FoodItem> candidates = foodItemRepository.findActiveExpiringOnOrBefore(
                userId, expiryService.today().plusDays(user.getExpiryThresholdDays()));

        int sent = 0;
        List<String> used = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        for (NotificationSender sender : senders) {
            NotificationChannelType channel = sender.channel();
            if (!sender.canReach(user)) {
                skipped.add(channel + ": turned off in your settings or missing contact details");
                continue;
            }
            if (!sender.isConfigured()) {
                skipped.add(channel + ": not configured on the server");
                continue;
            }

            List<Pending> pending = new ArrayList<>();
            for (FoodItem f : candidates) {
                AlertType type = alertTypeFor(f);
                Optional<NotificationLog> previous =
                        logRepository.findByFoodItemIdAndAlertTypeAndChannel(f.getId(), type, channel);
                if (previous.isEmpty() || isReminderDue(previous.get(), user, now)) {
                    pending.add(new Pending(f, type, previous.orElse(null)));
                }
            }
            if (pending.isEmpty()) {
                continue;
            }

            try {
                sender.send(user, buildAlert(pending));
            } catch (RuntimeException e) {
                // Not recorded, so the next run retries.
                log.warn("Failed to send {} alert to user {}: {}", channel, userId, e.getMessage());
                skipped.add(channel + ": delivery failed");
                continue;
            }
            for (Pending p : pending) {
                if (p.previous() == null) {
                    logRepository.save(new NotificationLog(p.item(), user, p.type(), channel, now));
                } else {
                    p.previous().markResent(now);
                }
            }
            sent += pending.size();
            used.add(channel.name());
            log.info("Sent {} {} alert(s) to user {}", pending.size(), channel, userId);
        }
        return new NotificationRunResult(sent, used, skipped);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> history(Long userId, int limit) {
        return logRepository.findRecentForUser(userId, PageRequest.of(0, limit)).stream()
                .map(NotificationResponse::from).toList();
    }

    public ChannelStatus channelStatus() {
        boolean email = false;
        for (NotificationSender s : senders) {
            if (s.channel() == NotificationChannelType.EMAIL) email = s.isConfigured();
        }
        return new ChannelStatus(email);
    }

    AlertType alertTypeFor(FoodItem item) {
        return expiryService.daysRemaining(item.getExpiryDate()) < 0 ? AlertType.EXPIRED : AlertType.EXPIRING_SOON;
    }

    private static boolean isReminderDue(NotificationLog previous, User user, Instant now) {
        int hours = user.getReminderIntervalHours();
        if (hours <= 0) {
            return false; // "once only"
        }
        Instant dueAt = previous.getSentAt().plus(Duration.ofHours(hours)).minus(SCHEDULE_SLACK);
        return !now.isBefore(dueAt);
    }

    private ExpiryAlert buildAlert(List<Pending> items) {
        List<ExpiryAlert.Line> soon = new ArrayList<>();
        List<ExpiryAlert.Line> expired = new ArrayList<>();
        boolean allRepeats = true;
        for (Pending p : items) {
            long days = expiryService.daysRemaining(p.item().getExpiryDate());
            var line = new ExpiryAlert.Line(p.item().getName(), p.item().getExpiryDate(), days);
            (days < 0 ? expired : soon).add(line);
            allRepeats &= p.previous() != null;
        }
        return new ExpiryAlert(soon, expired, allRepeats);
    }

    private record Pending(FoodItem item, AlertType type, NotificationLog previous) {}
}