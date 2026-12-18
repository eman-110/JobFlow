package com.jobflow.notification;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class NotificationDispatcherTest {
    @Test
    void routesEachChannelToItsRegisteredStrategy() {
        NotificationService email = mock(NotificationService.class);
        NotificationService sms = mock(NotificationService.class);
        NotificationDispatcher dispatcher = new NotificationDispatcher(Map.of(
                NotificationChannel.EMAIL.beanName(), email,
                NotificationChannel.SMS.beanName(), sms));

        dispatcher.send(NotificationChannel.SMS, "Application submitted.");

        verify(sms).sendNotification("Application submitted.");
        verify(email, never()).sendNotification("Application submitted.");
    }

    @Test
    void rejectsUnconfiguredChannelsInsteadOfFallingBack() {
        NotificationDispatcher dispatcher = new NotificationDispatcher(Map.of(
                NotificationChannel.EMAIL.beanName(), mock(NotificationService.class)));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> dispatcher.send(NotificationChannel.SMS, "Application submitted."));

        assertEquals("No notification provider is configured for channel 'sms'.",
                exception.getMessage());
    }

    @Test
    void parsesRequestChannelWithoutCaseSensitivity() {
        assertEquals(NotificationChannel.SMS,
                NotificationChannel.fromRequestValue("sMs"));
    }
}
