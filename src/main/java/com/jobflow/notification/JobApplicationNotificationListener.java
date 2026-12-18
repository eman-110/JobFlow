package com.jobflow.notification;

import com.jobflow.config.JobFlowProperties;
import com.jobflow.event.JobApplicationSubmittedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Profile("mysql")
public class JobApplicationNotificationListener {
    private static final Logger logger =
            LoggerFactory.getLogger(JobApplicationNotificationListener.class);

    private final NotificationDispatcher notifications;
    private final JobFlowProperties properties;

    public JobApplicationNotificationListener(
            NotificationDispatcher notifications, JobFlowProperties properties) {
        this.notifications = notifications;
        this.properties = properties;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationSubmitted(JobApplicationSubmittedEvent event) {
        if (!properties.isNotificationsEnabled()) {
            logger.debug("Notifications disabled; skipped application notification");
            return;
        }
        notifications.send(
                event.notificationChannel(),
                "Application submitted for " + event.jobTitle());
    }
}
