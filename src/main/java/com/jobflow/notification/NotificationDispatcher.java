package com.jobflow.notification;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

@Component
public class NotificationDispatcher {
    private final Map<NotificationChannel, NotificationService> strategies;

    public NotificationDispatcher(Map<String, NotificationService> notificationBeans) {
        Map<NotificationChannel, NotificationService> configuredStrategies =
                new EnumMap<>(NotificationChannel.class);
        for (NotificationChannel channel : NotificationChannel.values()) {
            NotificationService strategy = notificationBeans.get(channel.beanName());
            if (strategy != null) {
                configuredStrategies.put(channel, strategy);
            }
        }
        this.strategies = Map.copyOf(configuredStrategies);
    }

    public void send(NotificationChannel channel, String message) {
        if (channel == null) {
            throw new IllegalArgumentException("Notification channel is required.");
        }
        NotificationService strategy = strategies.get(channel);
        if (strategy == null) {
            throw new IllegalStateException(
                    "No notification provider is configured for channel '" + channel.name().toLowerCase() + "'.");
        }
        strategy.sendNotification(message);
    }
}
