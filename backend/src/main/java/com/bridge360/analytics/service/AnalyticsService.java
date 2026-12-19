package com.bridge360.analytics.service;

import com.bridge360.analytics.dto.AnalyticsDtos.AnalyticsResponse;
import com.bridge360.analytics.dto.AnalyticsDtos.ApplicationCounts;
import com.bridge360.analytics.dto.AnalyticsDtos.VacancyAnalyticsResponse;
import com.bridge360.analytics.dto.AnalyticsDtos.VacancyCounts;
import com.bridge360.application.model.ApplicationStatus;
import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.common.error.NotFoundException;
import com.bridge360.company.repository.CompanyRepository;
import com.bridge360.server.RequestContext;
import com.bridge360.service.AccessGuard;
import com.bridge360.vacancy.model.Vacancy;
import com.bridge360.vacancy.repository.VacancyRepository;

import java.util.List;

public class AnalyticsService {
    private final VacancyRepository vacancies;
    private final ApplicationRepository applications;
    private final CompanyRepository companies;

    public AnalyticsService(VacancyRepository vacancies, ApplicationRepository applications,
                            CompanyRepository companies) {
        this.vacancies = vacancies;
        this.applications = applications;
        this.companies = companies;
    }

    public AnalyticsResponse summary(RequestContext context) {
        if (context.role() == RequestContext.Role.COMPANY) {
            if (!companies.existsById(context.companyId())) {
                throw new NotFoundException("COMPANY_NOT_FOUND", "Company not found");
            }
            return new AnalyticsResponse(
                    new VacancyCounts(
                            vacancies.countByStatusAndCompany(Vacancy.Status.OPEN, context.companyId()),
                            vacancies.countByStatusAndCompany(Vacancy.Status.CLOSED, context.companyId())),
                    new ApplicationCounts(
                            applications.countByStatusAndCompany(ApplicationStatus.PROPOSED, context.companyId()),
                            applications.countByStatusAndCompany(ApplicationStatus.ACCEPTED, context.companyId()),
                            applications.countByStatusAndCompany(ApplicationStatus.REJECTED, context.companyId()),
                            applications.countByStatusAndCompany(ApplicationStatus.OFFER_CONFIRMED, context.companyId()),
                            applications.countByStatusAndCompany(ApplicationStatus.STARTED, context.companyId())));
        }
        AccessGuard.requireRecruiter(context);
        return new AnalyticsResponse(
                new VacancyCounts(
                        vacancies.countByStatus(Vacancy.Status.OPEN),
                        vacancies.countByStatus(Vacancy.Status.CLOSED)),
                new ApplicationCounts(
                        applications.countByStatus(ApplicationStatus.PROPOSED),
                        applications.countByStatus(ApplicationStatus.ACCEPTED),
                        applications.countByStatus(ApplicationStatus.REJECTED),
                        applications.countByStatus(ApplicationStatus.OFFER_CONFIRMED),
                        applications.countByStatus(ApplicationStatus.STARTED)));
    }

    public List<VacancyAnalyticsResponse> perVacancy(RequestContext context) {
        if (context.role() == RequestContext.Role.COMPANY) {
            if (!companies.existsById(context.companyId())) {
                throw new NotFoundException("COMPANY_NOT_FOUND", "Company not found");
            }
            return applications.countProposalsByVacancyAndCompany(context.companyId()).stream()
                    .map(row -> new VacancyAnalyticsResponse(row.vacancyId(), row.title(), row.proposals()))
                    .toList();
        }
        AccessGuard.requireRecruiter(context);
        return applications.countProposalsByVacancy().stream()
                .map(row -> new VacancyAnalyticsResponse(row.vacancyId(), row.title(), row.proposals()))
                .toList();
    }
}