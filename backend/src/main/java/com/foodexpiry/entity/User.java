package com.foodexpiry.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /** BCrypt hash, never the raw password. */
    @Column(nullable = false)
    private String password;

    @Column(length = 20)
    private String phone;

    /** False for accounts created with "Sign in with Google" until the user sets a password. */
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean localPassword = true;

    @Column(nullable = false)
    private boolean emailNotifications = true;

    /** Items expiring within this many days are "Expiring Soon". */
    @Column(nullable = false)
    private int expiryThresholdDays = 3;

    /** Repeat an alert every this many hours until the item is dealt with; 0 = alert once only. */
    @Column(nullable = false, columnDefinition = "integer default 24")
    private int reminderIntervalHours = 24;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean hasLocalPassword() { return localPassword; }
    public void setLocalPassword(boolean localPassword) { this.localPassword = localPassword; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isEmailNotifications() { return emailNotifications; }
    public void setEmailNotifications(boolean emailNotifications) { this.emailNotifications = emailNotifications; }
    public int getExpiryThresholdDays() { return expiryThresholdDays; }
    public void setExpiryThresholdDays(int expiryThresholdDays) { this.expiryThresholdDays = expiryThresholdDays; }
    public int getReminderIntervalHours() { return reminderIntervalHours; }
    public void setReminderIntervalHours(int reminderIntervalHours) { this.reminderIntervalHours = reminderIntervalHours; }
    public Instant getCreatedAt() { return createdAt; }
}
