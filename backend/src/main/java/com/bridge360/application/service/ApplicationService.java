package com.bridge360.application.service;

import com.bridge360.application.dto.ApplicationDtos;
import com.bridge360.application.dto.ApplicationDtos.HistoryResponse;
import com.bridge360.application.dto.ApplicationDtos.ProposeApplicationRequest;
import com.bridge360.application.dto.ApplicationDtos.StatusTransitionRequest;
import com.bridge360.application.model.Application;
import com.bridge360.application.model.ApplicationHistory;
import com.bridge360.application.model.ApplicationStatus;
import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.application.repository.HistoryRepository;
import com.bridge360.common.error.BadRequestException;
import com.bridge360.common.error.ConflictException;
import com.bridge360.common.error.NotFoundException;
import com.bridge360.common.validation.Validator;
import com.bridge360.server.RequestContext;
import com.bridge360.vacancy.model.Vacancy;
import com.bridge360.vacancy.repository.VacancyRepository;
import jakarta.persistence.EntityManagerFactory;

import java.time.LocalDateTime;
import java.util.List;

public class ApplicationService {
    private final ApplicationRepository applications;
    private final HistoryRepository history;
    private final VacancyRepository vacancies;
    private final EntityManagerFactory factory;

    public ApplicationService(ApplicationRepository applications,
                              HistoryRepository history,
                              VacancyRepository vacancies,
                              EntityManagerFactory factory) {
        this.applications = applications;
        this.history = history;
        this.vacancies = vacancies;
        this.factory = factory;
    }

    public ApplicationDtos.ApplicationResponse propose(RequestContext context, ProposeApplicationRequest request) {
        Validator.requireId(request.vacancyId(), "vacancyId");
        Validator.requireId(request.candidateId(), "candidateId");

        return factory.callInTransaction(em -> {
            Vacancy vacancy = vacancies.findById(em, request.vacancyId())
                    .orElseThrow(() -> new NotFoundException("VACANCY_NOT_FOUND", "Vacancy not found"));

            if (vacancy.getStatus() == Vacancy.Status.CLOSED) {
                throw new ConflictException("VACANCY_CLOSED", "Cannot propose application for a closed vacancy");
            }

            boolean exists = applications.existsByVacancyAndCandidate(em, request.vacancyId(), request.candidateId());
            if (exists) {
                throw new ConflictException("DUPLICATE_APPLICATION",
                        "Application already exists for this vacancy and candidate");
            }

            LocalDateTime now = LocalDateTime.now();
            Application application = new Application(
                    request.vacancyId(),
                    request.candidateId(),
                    ApplicationStatus.PROPOSED,
                    now,
                    now);
            applications.save(em, application);

            ApplicationHistory entry = new ApplicationHistory(
                    application.getId(),
                    null,
                    ApplicationStatus.PROPOSED,
                    context.role() == RequestContext.Role.RECRUITER ? "recruiter" : "company",
                    "Application proposed",
                    now);
            history.save(em, entry);

            return ApplicationDtos.ApplicationResponse.from(application);
        });
    }

    public ApplicationDtos.ApplicationResponse transitionStatus(RequestContext context, long applicationId,
                                                 StatusTransitionRequest request) {
        Validator.requireNotBlank(request.toStatus(), "toStatus");
        Validator.requireNotBlank(request.role(), "role");

        ApplicationStatus targetStatus;
        try {
            targetStatus = ApplicationStatus.valueOf(request.toStatus().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("INVALID_STATUS", "Invalid status: " + request.toStatus());
        }

        return factory.callInTransaction(em -> {
            Application application = applications.findById(em, applicationId)
                    .orElseThrow(() -> new NotFoundException("APPLICATION_NOT_FOUND", "Application not found"));

            ApplicationStatus currentStatus = application.getStatus();
            if (!currentStatus.canTransitionTo(targetStatus)) {
                throw new ConflictException("INVALID_TRANSITION",
                        "Cannot transition from " + currentStatus.apiValue() + " to " + targetStatus.apiValue());
            }

            LocalDateTime now = LocalDateTime.now();
            applications.updateStatus(em, applicationId, targetStatus, now);

            ApplicationHistory entry = new ApplicationHistory(
                    applicationId,
                    currentStatus,
                    targetStatus,
                    request.role().toLowerCase(),
                    request.reason(),
                    now);
            history.save(em, entry);

            return ApplicationDtos.ApplicationResponse.from(application);
        });
    }

    public ApplicationDtos.ApplicationResponse get(long applicationId) {
        Validator.requireId(applicationId, "id");
        return applications.findById(applicationId)
                .map(ApplicationDtos.ApplicationResponse::from)
                .orElseThrow(() -> new NotFoundException("APPLICATION_NOT_FOUND", "Application not found"));
    }

    public HistoryResponse getHistory(long applicationId) {
        Validator.requireId(applicationId, "id");
        Application application = applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("APPLICATION_NOT_FOUND", "Application not found"));

        List<ApplicationHistory> entries = history.findByApplicationId(applicationId);
        return HistoryResponse.from(applicationId, application.getStatus(), entries);
    }

    public List<ApplicationRepository.ApplicationCandidateRow> findByVacancyId(long vacancyId) {
        Validator.requireId(vacancyId, "vacancyId");
        return applications.findByVacancyIdWithCandidate(vacancyId);
    }
}
