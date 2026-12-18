package com.jobflow.event;

import com.jobflow.notification.NotificationChannel;

public record JobApplicationSubmittedEvent(
        Integer applicationId,
        Integer userId,
        Integer jobId,
        String jobTitle,
        NotificationChannel notificationChannel) {
}
