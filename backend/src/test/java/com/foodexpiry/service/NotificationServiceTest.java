package com.foodexpiry.service;

import com.foodexpiry.config.AppProperties;
import com.foodexpiry.entity.*;
import com.foodexpiry.notification.ExpiryAlert;
import com.foodexpiry.notification.NotificationSender;
import com.foodexpiry.notification.NotificationService;
import com.foodexpiry.repository.FoodItemRepository;
import com.foodexpiry.repository.NotificationLogRepository;
import com.foodexpiry.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private static final Instant NOW = TODAY.atTime(9, 0).toInstant(ZoneOffset.UTC);

    @Mock NotificationSender emailSender;
    @Mock FoodItemRepository foodItemRepository;
    @Mock NotificationLogRepository logRepository;
    @Mock UserRepository userRepository;

    private NotificationService service;
    private User user;
    private FoodItem milk;
    private FoodItem bread;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new NotificationService(List.of(emailSender), foodItemRepository, logRepository,
                userRepository, new ExpiryService(clock), clock);

        user = new User();
        user.setId(1L);
        user.setName("Sam");
        user.setEmail("sam@example.com");
        user.setExpiryThresholdDays(3);
        user.setReminderIntervalHours(0); // once only, unless a test says otherwise

        milk = item(10L, "Milk", TODAY.plusDays(1));
        bread = item(11L, "Bread", TODAY.minusDays(2));

        lenient().when(emailSender.channel()).thenReturn(NotificationChannelType.EMAIL);
        lenient().when(emailSender.isConfigured()).thenReturn(true);
        lenient().when(emailSender.canReach(user)).thenReturn(true);
        lenient().when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        lenient().when(foodItemRepository.findActiveExpiringOnOrBefore(1L, TODAY.plusDays(3)))
                .thenReturn(List.of(milk, bread));
        lenient().when(logRepository.findByFoodItemIdAndAlertTypeAndChannel(anyLong(), any(), any()))
                .thenReturn(Optional.empty());
    }

    @Test
    void sendsOneDigestAndRecordsEachItem() {
        var result = service.processUser(1L);

        ArgumentCaptor<ExpiryAlert> alert = ArgumentCaptor.forClass(ExpiryAlert.class);
        verify(emailSender, times(1)).send(eq(user), alert.capture());
        assertThat(alert.getValue().expiringSoon()).extracting(ExpiryAlert.Line::name).containsExactly("Milk");
        assertThat(alert.getValue().expired()).extracting(ExpiryAlert.Line::name).containsExactly("Bread");
        assertThat(alert.getValue().reminder()).isFalse();
        verify(logRepository, times(2)).save(any(NotificationLog.class));
        assertThat(result.alertsSent()).isEqualTo(2);
    }

    @Test
    void onceOnlyModeDoesNotRepeatAlerts() {
        alreadySent(milk, AlertType.EXPIRING_SOON, Duration.ofDays(5));
        alreadySent(bread, AlertType.EXPIRED, Duration.ofDays(5));

        var result = service.processUser(1L);

        verify(emailSender, never()).send(any(), any());
        assertThat(result.alertsSent()).isZero();
    }

    @Test
    void remindsAgainOnceTheIntervalHasPassed() {
        user.setReminderIntervalHours(24);
        NotificationLog milkLog = alreadySent(milk, AlertType.EXPIRING_SOON, Duration.ofHours(24));
        alreadySent(bread, AlertType.EXPIRED, Duration.ofHours(3)); // too recent

        var result = service.processUser(1L);

        ArgumentCaptor<ExpiryAlert> alert = ArgumentCaptor.forClass(ExpiryAlert.class);
        verify(emailSender).send(eq(user), alert.capture());
        assertThat(alert.getValue().expiringSoon()).extracting(ExpiryAlert.Line::name).containsExactly("Milk");
        assertThat(alert.getValue().expired()).isEmpty();
        assertThat(alert.getValue().reminder()).isTrue();
        assertThat(alert.getValue().subject()).startsWith("Reminder:");
        assertThat(milkLog.getTimesSent()).isEqualTo(2);
        assertThat(milkLog.getSentAt()).isEqualTo(NOW);
        verify(logRepository, never()).save(any()); // the existing row is updated
        assertThat(result.alertsSent()).isEqualTo(1);
    }

    @Test
    void hourlyReminderToleratesTheJobRunningSlightlyEarly() {
        user.setReminderIntervalHours(1);
        alreadySent(milk, AlertType.EXPIRING_SOON, Duration.ofMinutes(59));
        alreadySent(bread, AlertType.EXPIRED, Duration.ofMinutes(20));

        service.processUser(1L);

        ArgumentCaptor<ExpiryAlert> alert = ArgumentCaptor.forClass(ExpiryAlert.class);
        verify(emailSender).send(eq(user), alert.capture());
        assertThat(alert.getValue().expiringSoon()).extracting(ExpiryAlert.Line::name).containsExactly("Milk");
        assertThat(alert.getValue().expired()).isEmpty();
    }

    @Test
    void failedDeliveryIsNotRecordedSoItIsRetried() {
        doThrow(new RuntimeException("SMTP down")).when(emailSender).send(any(), any());

        var result = service.processUser(1L);

        verify(logRepository, never()).save(any());
        assertThat(result.alertsSent()).isZero();
        assertThat(result.skipped()).anyMatch(s -> s.contains("delivery failed"));
    }

    @Test
    void skipsChannelWhenUserOptedOut() {
        when(emailSender.canReach(user)).thenReturn(false);

        var result = service.processUser(1L);

        verify(emailSender, never()).send(any(), any());
        assertThat(result.skipped()).hasSize(1);
    }

    @Test
    void quietHoursWrapPastMidnight() {
        var n = new AppProperties.Notifications("-", null, 22, 7);
        assertThat(n.isQuietAt(23)).isTrue();
        assertThat(n.isQuietAt(3)).isTrue();
        assertThat(n.isQuietAt(7)).isFalse();
        assertThat(n.isQuietAt(12)).isFalse();
        assertThat(new AppProperties.Notifications("-", null, 0, 0).isQuietAt(3)).isFalse();
    }

    private NotificationLog alreadySent(FoodItem item, AlertType type, Duration ago) {
        NotificationLog l = new NotificationLog(item, user, type, NotificationChannelType.EMAIL, NOW.minus(ago));
        when(logRepository.findByFoodItemIdAndAlertTypeAndChannel(item.getId(), type, NotificationChannelType.EMAIL))
                .thenReturn(Optional.of(l));
        return l;
    }

    private FoodItem item(Long id, String name, LocalDate expiry) {
        FoodItem f = new FoodItem();
        f.setId(id);
        f.setName(name);
        f.setExpiryDate(expiry);
        f.setUser(user);
        return f;
    }
}