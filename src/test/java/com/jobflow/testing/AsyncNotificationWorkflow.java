package com.jobflow.testing;

import com.jobflow.notification.NotificationService;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

final class AsyncNotificationWorkflow {
    private final NotificationService notification;
    private final Executor executor;
    private final Duration timeout;

    AsyncNotificationWorkflow(NotificationService notification, Executor executor, Duration timeout) {
        this.notification = notification;
        this.executor = executor;
        this.timeout = timeout;
    }

    CompletableFuture<Void> send(String message) {
        return CompletableFuture.runAsync(
                        () -> notification.sendNotification(message), executor)
                .orTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS);
    }
}
