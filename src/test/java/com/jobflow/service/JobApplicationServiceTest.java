package com.jobflow.service;

import com.jobflow.persistence.entity.CompanyEntity;
import com.jobflow.persistence.entity.JobEntity;
import com.jobflow.persistence.entity.UserEntity;
import com.jobflow.persistence.repository.ApplicationJpaRepository;
import com.jobflow.persistence.repository.JobJpaRepository;
import com.jobflow.persistence.repository.UserJpaRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JobApplicationServiceTest {
    @ParameterizedTest
    @ValueSource(strings = {"uq_applications_user_job", "applications.uq_applications_user_job"})
    void translatesConcurrentDuplicateInsertIntoBusinessConflict(String constraintName) {
        UserJpaRepository users = mock(UserJpaRepository.class);
        JobJpaRepository jobs = mock(JobJpaRepository.class);
        ApplicationJpaRepository applications = mock(ApplicationJpaRepository.class);
        UserEntity user = new UserEntity(1, "Applicant", "applicant@example.test");
        JobEntity job = new JobEntity(
                2, new CompanyEntity(3, "Example Co", null, "US"),
                "Developer", "Remote", new BigDecimal("100000.00"));

        when(users.findById(1)).thenReturn(Optional.of(user));
        when(jobs.findById(2)).thenReturn(Optional.of(job));
        when(applications.existsByUser_IdAndJob_Id(1, 2)).thenReturn(false);
        when(applications.saveAndFlush(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new DataIntegrityViolationException(
                        "duplicate application",
                        new ConstraintViolationException(
                                "duplicate application", null, "insert into applications",
                                constraintName)));

        JobApplicationService service = new JobApplicationService(users, jobs, applications);

        assertThrows(IllegalStateException.class, () -> service.apply(1, 2));
    }

    @Test
    void doesNotMisreportUnrelatedDatabaseConstraintFailuresAsDuplicateApplications() {
        UserJpaRepository users = mock(UserJpaRepository.class);
        JobJpaRepository jobs = mock(JobJpaRepository.class);
        ApplicationJpaRepository applications = mock(ApplicationJpaRepository.class);
        UserEntity user = new UserEntity(1, "Applicant", "applicant@example.test");
        JobEntity job = new JobEntity(
                2, new CompanyEntity(3, "Example Co", null, "US"),
                "Developer", "Remote", new BigDecimal("100000.00"));
        DataIntegrityViolationException databaseFailure = new DataIntegrityViolationException(
                "unrelated constraint violation",
                new ConstraintViolationException(
                        "unrelated constraint violation", null, "insert into applications",
                        "fk_applications_job"));

        when(users.findById(1)).thenReturn(Optional.of(user));
        when(jobs.findById(2)).thenReturn(Optional.of(job));
        when(applications.existsByUser_IdAndJob_Id(1, 2)).thenReturn(false);
        when(applications.saveAndFlush(org.mockito.ArgumentMatchers.any()))
                .thenThrow(databaseFailure);

        JobApplicationService service = new JobApplicationService(users, jobs, applications);

        org.junit.jupiter.api.Assertions.assertSame(databaseFailure,
                assertThrows(DataIntegrityViolationException.class, () -> service.apply(1, 2)));
    }
}
