package com.jobflow.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

        assertEquals(explicit.getId() + 1, generated.getId());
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
