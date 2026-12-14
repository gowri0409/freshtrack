package com.foodexpiry.notification;

import com.foodexpiry.config.AppProperties;
import com.foodexpiry.entity.NotificationChannelType;
import com.foodexpiry.entity.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;

/** Sends the branded HTML alert (with a plain-text fallback) from "FreshTrack &lt;your sender address&gt;". */
@Component
public class EmailNotificationSender implements NotificationSender {

    private static final ClassPathResource LOGO = new ClassPathResource("email/logo.png");

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties.Email config;
    private final AppProperties.Brand brand;

    public EmailNotificationSender(ObjectProvider<JavaMailSender> mailSender, AppProperties properties) {
        this.mailSender = mailSender;
        this.config = properties.notifications().email();
        this.brand = properties.brand();
    }

    @Override
    public NotificationChannelType channel() {
        return NotificationChannelType.EMAIL;
    }

    @Override
    public boolean isConfigured() {
        return config.enabled() && mailSender.getIfAvailable() != null;
    }

    @Override
    public boolean canReach(User user) {
        return user.isEmailNotifications() && user.getEmail() != null;
    }

    @Override
    public void send(User user, ExpiryAlert alert) {
        JavaMailSender sender = mailSender.getObject();
        MimeMessage message = sender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(config.from(), brand.name()); // shows as "FreshTrack" in the inbox
            helper.setTo(user.getEmail());
            helper.setSubject(alert.subject());
            helper.setText(alert.longText(user.getName(), brand.name()),
                    EmailTemplate.render(alert, user.getName(), brand.name(), brand.appUrl()));
            helper.addInline("logo", LOGO, "image/png");
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new MailSendException("Could not build alert email", e);
        }
        sender.send(message);
    }
}
