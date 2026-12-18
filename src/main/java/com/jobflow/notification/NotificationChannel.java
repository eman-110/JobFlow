package com.jobflow.notification;

import java.util.Locale;

public enum NotificationChannel {
    EMAIL("emailNotification"),
    SMS("smsNotification");

    private final String beanName;

    NotificationChannel(String beanName) {
        this.beanName = beanName;
    }

    public String beanName() {
        return beanName;
    }

    public static NotificationChannel fromRequestValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Notification channel is required.");
        }

        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Unsupported notification channel: " + value + ". Supported channels are email and sms.",
                    exception);
        }
    }
}
