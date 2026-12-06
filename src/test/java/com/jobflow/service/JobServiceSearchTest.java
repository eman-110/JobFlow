package com.jobflow.service;

import com.jobflow.model.Job;
import com.jobflow.notification.EmailNotification;
import com.jobflow.repository.JobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobServiceSearchTest {
    private JobService service;

    @BeforeEach
    void setUp() {
        service = new JobService(new JobRepository(List.of(
                new Job(1, "Java Developer", "Company A", "Lahore", 80000),
                new Job(2, "Java Backend Engineer", "Company B", "Karachi", 99999),
                new Job(3, "Data Analyst", "Company C", "Islamabad", 100000)
        )), new EmailNotification());
    }

    @ParameterizedTest
    @MethodSource("matchingQueries")
    void searchMatchesTitlesCaseInsensitivelyAndPartially(
            String query, List<String> expectedTitles) {
        List<String> actualTitles = service.searchByTitle(query).stream()
                .map(job -> job.getTitle())
                .toList();

        assertEquals(expectedTitles, actualTitles);
    }

    private static Stream<Arguments> matchingQueries() {
        return Stream.of(
                Arguments.of("java", List.of("Java Developer", "Java Backend Engineer")),
                Arguments.of("JAVA", List.of("Java Developer", "Java Backend Engineer")),
                Arguments.of("backend", List.of("Java Backend Engineer")),
                Arguments.of("ANAL", List.of("Data Analyst"))
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "no matching title"})
    void returnsEmptyForNullBlankOrNonMatchingQueries(String query) {
        assertEquals(List.of(), service.searchByTitle(query));
    }
}
