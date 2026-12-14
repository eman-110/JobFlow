package com.jobflow.model;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Provide;
import net.jqwik.api.Property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JobPropertyTest {
    @Property(tries = 250)
    void finiteNonnegativeSalaryIsPreservedByCreationAndUpdate(
            @ForAll("validSalaries") double salary) {
        Job job = new Job("Developer", "Example Co", "London", salary);

        assertEquals(salary, job.getSalary());
        job.updateSalary(salary);
        assertEquals(salary, job.getSalary());
    }

    @Property(tries = 100)
    void negativeOrNonFiniteSalaryCannotBeCreated(
            @ForAll("invalidSalaries") double salary) {
        assertThrows(IllegalArgumentException.class,
                () -> new Job("Developer", "Example Co", "London", salary));

        Job job = new Job("Developer", "Example Co", "London", 100000);
        assertThrows(IllegalArgumentException.class, () -> job.updateSalary(salary));
        assertEquals(100000, job.getSalary());
    }

    @Provide
    Arbitrary<Double> validSalaries() {
        return Arbitraries.doubles().between(0.0, 1_000_000_000_000.0);
    }

    @Provide
    Arbitrary<Double> invalidSalaries() {
        return Arbitraries.oneOf(
                Arbitraries.doubles().between(-1_000_000_000_000.0, -0.01),
                Arbitraries.of(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY));
    }
}
