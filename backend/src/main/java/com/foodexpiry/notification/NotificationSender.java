package com.foodexpiry.notification;

import com.foodexpiry.entity.NotificationChannelType;
import com.foodexpiry.entity.User;

/** One delivery channel (e.g. email). Add a new channel by adding a bean. */
public interface NotificationSender {

    NotificationChannelType channel();

    /** Whether the server has credentials for this channel. */
    boolean isConfigured();

    /** Whether this user opted in and has the contact details the channel needs. */
    boolean canReach(User user);

    /** Deliver the alert; throws on failure so the caller does not record it as sent. */
    void send(User user, ExpiryAlert alert);
}
