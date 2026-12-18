package com.jobflow.service;

import com.jobflow.event.JobApplicationSubmittedEvent;
import com.jobflow.notification.NotificationChannel;
import com.jobflow.persistence.entity.ApplicationEntity;
import com.jobflow.persistence.entity.JobEntity;
import com.jobflow.persistence.entity.UserEntity;
import com.jobflow.persistence.repository.ApplicationJpaRepository;
import com.jobflow.persistence.repository.JobJpaRepository;
import com.jobflow.persistence.repository.UserJpaRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.annotation.Profile;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("mysql")
@Transactional
public class JobApplicationService {
    private static final String UNIQUE_APPLICATION_CONSTRAINT = "uq_applications_user_job";

    private final UserJpaRepository users;
    private final JobJpaRepository jobs;
    private final ApplicationJpaRepository applications;
    private final ApplicationEventPublisher eventPublisher;

    public JobApplicationService(
            UserJpaRepository users,
            JobJpaRepository jobs,
            ApplicationJpaRepository applications,
            ApplicationEventPublisher eventPublisher) {
        this.users = users;
        this.jobs = jobs;
        this.applications = applications;
        this.eventPublisher = eventPublisher;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public ApplicationEntity apply(Integer userId, Integer jobId) {
        return apply(userId, jobId, NotificationChannel.EMAIL);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public ApplicationEntity apply(Integer userId, Integer jobId, NotificationChannel channel) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User " + userId + " does not exist."));
        return createApplication(user, jobId, channel);
    }

    @PreAuthorize("hasRole('USER')")
    public ApplicationEntity applyForAuthenticatedUserId(Integer userId, Integer jobId) {
        return applyAuthenticatedUser(userId, jobId, NotificationChannel.EMAIL);
    }

    @PreAuthorize("hasRole('USER')")
    public ApplicationEntity applyForAuthenticatedUserId(
            Integer userId, Integer jobId, NotificationChannel channel) {
        return applyAuthenticatedUser(userId, jobId, channel);
    }

    private ApplicationEntity applyAuthenticatedUser(
            Integer userId, Integer jobId, NotificationChannel channel) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Authenticated user ID must be positive.");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)
                || !String.valueOf(userId).equals(jwtAuthentication.getToken().getSubject())) {
            throw new AccessDeniedException("Authenticated identity does not match the requested user.");
        }
        UserEntity user = users.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user does not exist."));
        return createApplication(user, jobId, channel);
    }

    private ApplicationEntity createApplication(
            UserEntity user, Integer jobId, NotificationChannel channel) {
        if (jobId == null || jobId <= 0) {
            throw new IllegalArgumentException("Job ID must be positive.");
        }
        if (channel == null) {
            throw new IllegalArgumentException("Notification channel is required.");
        }

        JobEntity job = jobs.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Job " + jobId + " does not exist."));
        if (applications.existsByUser_IdAndJob_Id(user.getId(), jobId)) {
            throw duplicateApplication(user.getId(), jobId);
        }

        ApplicationEntity application;
        try {
            application = applications.saveAndFlush(new ApplicationEntity(user, job));
        } catch (DataIntegrityViolationException exception) {
            if (!violatesUniqueApplicationConstraint(exception)) {
                throw exception;
            }
            throw duplicateApplication(user.getId(), jobId);
        }

        eventPublisher.publishEvent(new JobApplicationSubmittedEvent(
                application.getId(),
                user.getId(),
                job.getId(),
                job.getTitle(),
                channel));
        return application;
    }

    private static IllegalStateException duplicateApplication(Integer userId, Integer jobId) {
        return new IllegalStateException(
                "User " + userId + " has already applied for job " + jobId + ".");
    }

    private static boolean violatesUniqueApplicationConstraint(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                if (UNIQUE_APPLICATION_CONSTRAINT.equals(constraintName)
                        || (constraintName != null
                        && constraintName.endsWith("." + UNIQUE_APPLICATION_CONSTRAINT))) {
                    return true;
                }
            }
        }
        return false;
    }
}
