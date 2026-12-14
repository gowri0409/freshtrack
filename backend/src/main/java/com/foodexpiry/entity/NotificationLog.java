package com.foodexpiry.entity;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * One row per (item, alert type, channel): when it was last delivered and how many times.
 * Reminders update the row instead of adding new ones.
 */
@Entity
@Table(name = "notification_logs",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_notification_once",
                columnNames = {"food_item_id", "alert_type", "channel"}))
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_item_id", nullable = false)
    private FoodItem foodItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 20)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private NotificationChannelType channel;

    /** When this alert was last delivered. */
    @Column(nullable = false)
    private Instant sentAt;

    @Column(nullable = false, columnDefinition = "integer default 1")
    private int timesSent = 1;

    public NotificationLog() {}

    public NotificationLog(FoodItem foodItem, User user, AlertType alertType, NotificationChannelType channel,
                           Instant sentAt) {
        this.foodItem = foodItem;
        this.user = user;
        this.alertType = alertType;
        this.channel = channel;
        this.sentAt = sentAt;
    }

    public void markResent(Instant at) {
        this.sentAt = at;
        this.timesSent = Math.max(timesSent, 1) + 1;
    }

    public Long getId() { return id; }
    public FoodItem getFoodItem() { return foodItem; }
    public User getUser() { return user; }
    public AlertType getAlertType() { return alertType; }
    public NotificationChannelType getChannel() { return channel; }
    public Instant getSentAt() { return sentAt; }
    public int getTimesSent() { return timesSent; }
}