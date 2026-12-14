package com.jobflow.testing;

import com.jobflow.notification.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AsyncNotificationWorkflowTest {
    private ExecutorService executor;

    @BeforeEach
    void createExecutor() {
        executor = Executors.newSingleThreadExecutor();
    }

    @AfterEach
    void stopExecutor() throws InterruptedException {
        executor.shutdownNow();
        assertTrue(executor.awaitTermination(2, TimeUnit.SECONDS));
    }

    @Test
    void completesAndEventuallyDeliversNotification() {
        List<String> delivered = new CopyOnWriteArrayList<>();
        AsyncNotificationWorkflow workflow = new AsyncNotificationWorkflow(
                delivered::add, executor, Duration.ofSeconds(2));

        var completion = workflow.send("Job application received.");

        await().atMost(Duration.ofSeconds(3)).until(completion::isDone);
        completion.join();
        assertEquals(List.of("Job application received."), delivered);
    }

    @Test
    void reportsTimeoutWithoutSleepingOrLeakingBlockedWorker() throws Exception {
        CountDownLatch notificationStarted = new CountDownLatch(1);
        CountDownLatch releaseNotification = new CountDownLatch(1);
        NotificationService blockingNotification = message -> {
            notificationStarted.countDown();
            try {
                releaseNotification.await();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Notification interrupted.", exception);
            }
        };
        AsyncNotificationWorkflow workflow = new AsyncNotificationWorkflow(
                blockingNotification, executor, Duration.ofMillis(250));

        try {
            var completion = workflow.send("Notification with a deadline.");
            assertTrue(notificationStarted.await(1, TimeUnit.SECONDS));

            ExecutionException failure = assertThrows(
                    ExecutionException.class, () -> completion.get(1, TimeUnit.SECONDS));
            assertInstanceOf(TimeoutException.class, failure.getCause());
        } finally {
            releaseNotification.countDown();
        }
    }

    @Test
    void preservesNotificationFailuresOnTheCompletionStage() {
        AsyncNotificationWorkflow workflow = new AsyncNotificationWorkflow(
                message -> {
                    throw new IllegalStateException("Delivery failed.");
                },
                executor,
                Duration.ofSeconds(2)
        );

        ExecutionException failure = assertThrows(
                ExecutionException.class,
                () -> workflow.send("Failing notification.").get(1, TimeUnit.SECONDS));

        assertInstanceOf(IllegalStateException.class, failure.getCause());
        assertEquals("Delivery failed.", failure.getCause().getMessage());
    }
}
