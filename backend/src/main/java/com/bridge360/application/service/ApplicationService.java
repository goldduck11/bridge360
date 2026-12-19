package com.bridge360.application.service;

import com.bridge360.application.dto.ApplicationDtos.ApplicationListItem;
import com.bridge360.application.dto.ApplicationDtos.ApplicationResponse;
import com.bridge360.application.dto.ApplicationDtos.CreateApplicationRequest;
import com.bridge360.application.dto.ApplicationDtos.HistoryResponse;
import com.bridge360.application.dto.ApplicationDtos.RejectRequest;
import com.bridge360.application.model.Application;
import com.bridge360.application.model.ApplicationHistory;
import com.bridge360.application.model.ApplicationStatus;
import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.application.repository.HistoryRepository;
import com.bridge360.candidate.repository.CandidateRepository;
import com.bridge360.common.error.BadRequestException;
import com.bridge360.common.error.ConflictException;
import com.bridge360.common.error.NotFoundException;
import com.bridge360.common.validation.Validator;
import com.bridge360.relocation.repository.RelocationRepository;
import com.bridge360.server.RequestContext;
import com.bridge360.service.AccessGuard;
import com.bridge360.vacancy.model.Vacancy;
import com.bridge360.vacancy.repository.VacancyRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.time.LocalDateTime;
import java.util.List;

public class ApplicationService {
    private static final List<String> RELOCATION_ITEMS = List.of(
            "Разрешение на работу",
            "Виза",
            "Жильё",
            "Первичное обустройство");

    private final ApplicationRepository applications;
    private final VacancyRepository vacancies;
    private final CandidateRepository candidates;
    private final HistoryRepository histories;
    private final RelocationRepository relocations;
    private final EntityManagerFactory factory;

    public ApplicationService(ApplicationRepository applications, VacancyRepository vacancies,
                              CandidateRepository candidates, HistoryRepository histories,
                              RelocationRepository relocations, EntityManagerFactory factory) {
        this.applications = applications;
        this.vacancies = vacancies;
        this.candidates = candidates;
        this.histories = histories;
        this.relocations = relocations;
        this.factory = factory;
    }

    public ApplicationResponse propose(RequestContext context, CreateApplicationRequest request) {
        AccessGuard.requireRecruiter(context);
        Validator.requireId(request.vacancyId(), "vacancyId");
        Validator.requireId(request.candidateId(), "candidateId");
        return factory.callInTransaction(em -> {
            Vacancy vacancy = findVacancy(em, request.vacancyId());
            requireVacancyOpen(vacancy);
            candidates.findById(em, request.candidateId())
                    .orElseThrow(() -> new NotFoundException("CANDIDATE_NOT_FOUND", "Candidate not found"));
            if (applications.existsByVacancyAndCandidate(em, request.vacancyId(), request.candidateId())) {
                throw new ConflictException("DUPLICATE_APPLICATION", "Candidate already proposed to this vacancy");
            }
            LocalDateTime now = LocalDateTime.now();
            Application application = new Application(
                    request.vacancyId(),
                    request.candidateId(),
                    ApplicationStatus.PROPOSED,
                    now,
                    now);
            applications.save(em, application);
            histories.save(em, new ApplicationHistory(
                    application.getId(),
                    null,
                    ApplicationStatus.PROPOSED,
                    "recruiter",
                    null,
                    now));
            return ApplicationResponse.from(application);
        });
    }

    public ApplicationResponse accept(RequestContext context, long applicationId) {
        AccessGuard.requireCompany(context);
        return factory.callInTransaction(em -> {
            Application application = findApplication(em, applicationId);
            Vacancy vacancy = findVacancy(em, application.getVacancyId());
            AccessGuard.requireCompanyOwns(context, vacancy);
            requireVacancyOpen(vacancy);
            if (application.getStatus() != ApplicationStatus.PROPOSED) {
                throw new ConflictException("INVALID_STATUS", "Only proposed application can be accepted");
            }
            LocalDateTime now = LocalDateTime.now();
            applications.updateStatus(em, applicationId, ApplicationStatus.ACCEPTED, now);
            histories.save(em, new ApplicationHistory(
                    applicationId,
                    application.getStatus(),
                    ApplicationStatus.ACCEPTED,
                    "company",
                    null,
                    now));
            return ApplicationResponse.from(applicationWithStatus(application, ApplicationStatus.ACCEPTED));
        });
    }

    public ApplicationResponse reject(RequestContext context, long applicationId, RejectRequest request) {
        AccessGuard.requireCompany(context);
        return factory.callInTransaction(em -> {
            Application application = findApplication(em, applicationId);
            Vacancy vacancy = findVacancy(em, application.getVacancyId());
            AccessGuard.requireCompanyOwns(context, vacancy);
            if (request.reason() == null || request.reason().isBlank()) {
                throw new BadRequestException("VALIDATION_ERROR", "Rejection reason must not be blank");
            }
            requireVacancyOpen(vacancy);
            if (application.getStatus() != ApplicationStatus.PROPOSED) {
                throw new ConflictException("INVALID_STATUS", "Only proposed application can be rejected");
            }
            LocalDateTime now = LocalDateTime.now();
            applications.updateStatus(em, applicationId, ApplicationStatus.REJECTED, now);
            histories.save(em, new ApplicationHistory(
                    applicationId,
                    application.getStatus(),
                    ApplicationStatus.REJECTED,
                    "company",
                    request.reason().trim(),
                    now));
            return ApplicationResponse.from(applicationWithStatus(application, ApplicationStatus.REJECTED));
        });
    }

    public ApplicationResponse confirmOffer(RequestContext context, long applicationId) {
        AccessGuard.requireCompany(context);
        return factory.callInTransaction(em -> {
            Application application = findApplication(em, applicationId);
            Vacancy vacancy = findVacancy(em, application.getVacancyId());
            AccessGuard.requireCompanyOwns(context, vacancy);
            requireVacancyOpen(vacancy);
            if (application.getStatus() == ApplicationStatus.OFFER_CONFIRMED) {
                throw new ConflictException("ALREADY_CONFIRMED", "Offer is already confirmed");
            }
            if (application.getStatus() != ApplicationStatus.ACCEPTED) {
                throw new ConflictException("INVALID_STATUS", "Offer can be confirmed only for accepted application");
            }
            LocalDateTime now = LocalDateTime.now();
            applications.updateStatus(em, applicationId, ApplicationStatus.OFFER_CONFIRMED, now);
            for (String item : RELOCATION_ITEMS) {
                relocations.insertIfAbsent(em, applicationId, item);
            }
            histories.save(em, new ApplicationHistory(
                    applicationId,
                    application.getStatus(),
                    ApplicationStatus.OFFER_CONFIRMED,
                    "company",
                    null,
                    now));
            return ApplicationResponse.from(applicationWithStatus(application, ApplicationStatus.OFFER_CONFIRMED));
        });
    }

    public ApplicationResponse start(RequestContext context, long applicationId) {
        AccessGuard.requireRecruiter(context);
        return factory.callInTransaction(em -> {
            Application application = findApplication(em, applicationId);
            Vacancy vacancy = findVacancy(em, application.getVacancyId());
            requireVacancyOpen(vacancy);
            if (application.getStatus() != ApplicationStatus.OFFER_CONFIRMED) {
                throw new ConflictException("INVALID_STATUS", "Only offer_confirmed application can be started");
            }
            LocalDateTime now = LocalDateTime.now();
            applications.updateStatus(em, applicationId, ApplicationStatus.STARTED, now);
            histories.save(em, new ApplicationHistory(
                    applicationId,
                    application.getStatus(),
                    ApplicationStatus.STARTED,
                    "recruiter",
                    null,
                    now));
            return ApplicationResponse.from(applicationWithStatus(application, ApplicationStatus.STARTED));
        });
    }

    public List<ApplicationListItem> listByVacancy(RequestContext context, long vacancyId) {
        Vacancy vacancy = vacancies.findById(vacancyId)
                .orElseThrow(() -> new NotFoundException("VACANCY_NOT_FOUND", "Vacancy not found"));
        if (context.role() == RequestContext.Role.COMPANY) {
            AccessGuard.requireCompanyOwns(context, vacancy);
        } else {
            AccessGuard.requireRecruiter(context);
        }
        return applications.findByVacancyIdWithCandidate(vacancyId).stream()
                .map(row -> new ApplicationListItem(
                        row.applicationId(),
                        row.candidateId(),
                        row.candidateName(),
                        row.specialization(),
                        row.experienceYears(),
                        row.salaryExpectation(),
                        row.status().apiValue()))
                .toList();
    }

    public List<HistoryResponse> history(RequestContext context, long applicationId) {
        Application application = applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("APPLICATION_NOT_FOUND", "Application not found"));
        Vacancy vacancy = vacancies.findById(application.getVacancyId())
                .orElseThrow(() -> new NotFoundException("VACANCY_NOT_FOUND", "Vacancy not found"));
        if (context.role() == RequestContext.Role.COMPANY) {
            AccessGuard.requireCompanyOwns(context, vacancy);
        } else {
            AccessGuard.requireRecruiter(context);
        }
        return histories.findByApplicationId(applicationId).stream()
                .map(HistoryResponse::from)
                .toList();
    }

    public String csv(RequestContext context, long vacancyId) {
        List<ApplicationListItem> items = listByVacancy(context, vacancyId);
        StringBuilder csv = new StringBuilder();
        csv.append("application_id,candidate_id,candidate_name,specialization,experience_years,salary_expectation,status\n");
        for (ApplicationListItem item : items) {
            csv.append(item.applicationId()).append(',')
                    .append(item.candidateId()).append(',')
                    .append(csvEscape(item.candidateName())).append(',')
                    .append(csvEscape(item.specialization())).append(',')
                    .append(item.experienceYears()).append(',')
                    .append(item.salaryExpectation()).append(',')
                    .append(item.status()).append('\n');
        }
        return csv.toString();
    }

    private static String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private Application findApplication(EntityManager em, long id) {
        return applications.findById(em, id)
                .orElseThrow(() -> new NotFoundException("APPLICATION_NOT_FOUND", "Application not found"));
    }

    private Vacancy findVacancy(EntityManager em, long id) {
        return vacancies.findById(em, id)
                .orElseThrow(() -> new NotFoundException("VACANCY_NOT_FOUND", "Vacancy not found"));
    }

    private static void requireVacancyOpen(Vacancy vacancy) {
        if (vacancy.getStatus() != Vacancy.Status.OPEN) {
            throw new ConflictException("VACANCY_CLOSED", "Vacancy is closed");
        }
    }

    private static Application applicationWithStatus(Application application, ApplicationStatus status) {
        return new Application(
                application.getId(),
                application.getVacancyId(),
                application.getCandidateId(),
                status,
                application.getCreatedAt(),
                application.getUpdatedAt());
    }
}