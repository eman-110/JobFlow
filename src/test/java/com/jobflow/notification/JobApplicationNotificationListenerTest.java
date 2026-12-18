package com.jobflow.notification;

import com.jobflow.config.JobFlowProperties;
import com.jobflow.event.JobApplicationSubmittedEvent;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class JobApplicationNotificationListenerTest {
    @Test
    void dispatchesApplicationNotificationForTheEventChannelWhenEnabled() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        JobFlowProperties properties = new JobFlowProperties();
        properties.setNotificationsEnabled(true);
        JobApplicationNotificationListener listener =
                new JobApplicationNotificationListener(dispatcher, properties);
        JobApplicationSubmittedEvent event =
                new JobApplicationSubmittedEvent(12, 4, 8, "Developer", NotificationChannel.SMS);

        listener.onApplicationSubmitted(event);

        verify(dispatcher).send(NotificationChannel.SMS, "Application submitted for Developer");
    }

    @Test
    void skipsApplicationNotificationWhenDisabled() {
        NotificationDispatcher dispatcher = mock(NotificationDispatcher.class);
        JobFlowProperties properties = new JobFlowProperties();
        properties.setNotificationsEnabled(false);
        JobApplicationNotificationListener listener =
                new JobApplicationNotificationListener(dispatcher, properties);

        listener.onApplicationSubmitted(
                new JobApplicationSubmittedEvent(12, 4, 8, "Developer", NotificationChannel.EMAIL));

        verify(dispatcher, never()).send(NotificationChannel.EMAIL, "Application submitted for Developer");
    }
}
