package com.jobflow.model;

import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobTest {

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, -100.0})
    void shouldRejectNegativeSalaries(double salary) {
        assertThrows(IllegalArgumentException.class,
                () -> new Job("Developer", "Example Co", "London", salary));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, Double.MIN_VALUE})
    void shouldAcceptBoundaryAndPositiveSalaries(double salary) {
        Job job = new Job("Developer", "Example Co", "London", salary);

        assertEquals(salary, job.getSalary());
    }

    @Test
    void shouldAdvanceGeneratedIdsPastAnExplicitId() {
        Job beforeExplicit = new Job("Before explicit ID", "Example Co", "London", 100000);
        Job explicit = new Job(
                beforeExplicit.getId() + 1, "Explicit ID", "Example Co", "London", 100000
        );

        Job generated = new Job("Generated ID", "Example Co", "London", 100000);

        assertTrue(generated.getId() > explicit.getId());
    }

    @Test
    void shouldAssignPersistentIdOnlyWhenPositive() {
        Job job = new Job("Developer", "Example Co", "London", 100000);
        job.assignPersistentId(42);

        assertEquals(42, job.getId());
        assertThrows(IllegalArgumentException.class, () -> job.assignPersistentId(0));
        assertThrows(IllegalArgumentException.class, () -> job.assignPersistentId(-1));
        assertEquals(42, job.getId());
    }

    @Test
    void shouldUpdateDetailsAndExposeThemThroughGetters() {
        Job job = new Job("Developer", "Example Co", "London", 100000);

        job.updateDetails("Senior Developer", "New Co", "Remote", 125000);

        assertEquals("Senior Developer", job.getTitle());
        assertEquals("New Co", job.getCompany());
        assertEquals("Remote", job.getLocation());
        assertEquals(125000, job.getSalary());

        assertThrows(IllegalArgumentException.class,
                () -> job.updateDetails("Invalid", "Invalid Co", "Nowhere", -1));
        assertEquals("Senior Developer", job.getTitle());
        assertEquals("New Co", job.getCompany());
        assertEquals("Remote", job.getLocation());
        assertEquals(125000, job.getSalary());
    }

    @Test
    @ResourceLock(Resources.SYSTEM_OUT)
    void shouldApplyOnceAndReportWhenAlreadyApplied() {
        Job job = new Job("Developer", "Example Co", "London", 100000);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;

        try (PrintStream capturedOut = new PrintStream(output)) {
            System.setOut(capturedOut);
            job.apply();
            job.apply();
        } finally {
            System.setOut(originalOut);
        }

        assertEquals(JobStatus.APPLIED, job.getStatus());
        assertEquals(
                "Application submitted." + System.lineSeparator()
                        + "Already applied." + System.lineSeparator(),
                output.toString()
        );
    }

    @Test
    void shouldPreserveExplicitInitialStatusAndDefaultNullToSaved() {
        Job applied = new Job(20, "Applied", "Example Co", "London", 100000, JobStatus.APPLIED);
        Job defaulted = new Job(21, "Defaulted", "Example Co", "London", 100000, null);

        assertEquals(JobStatus.APPLIED, applied.getStatus());
        assertEquals(JobStatus.SAVED, defaulted.getStatus());
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void shouldRejectNonFiniteSalaries(double salary) {
        assertThrows(IllegalArgumentException.class,
                () -> new Job("Developer", "Example Co", "London", salary));
    }

    @Test
    void shouldRejectInvalidStatusTransitionWithoutChangingCurrentStatus() {
        Job job = new Job("Developer", "Example Co", "London", 100000);

        assertThrows(IllegalStateException.class, () -> job.updateStatus(JobStatus.INTERVIEW));
        assertEquals(JobStatus.SAVED, job.getStatus());
    }

    @Test
    void shouldAllowStatusTransitionsAlongTheDefinedPath() {
        Job job = new Job("Developer", "Example Co", "London", 100000);

        job.updateStatus(JobStatus.APPLIED);
        job.updateStatus(JobStatus.INTERVIEW);

        assertEquals(JobStatus.INTERVIEW, job.getStatus());
    }
}
