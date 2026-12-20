package com.bridge360.vacancy.service;

import com.bridge360.application.model.ApplicationStatus;
import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.common.error.BadRequestException;
import com.bridge360.common.error.ConflictException;
import com.bridge360.common.error.ForbiddenException;
import com.bridge360.common.error.NotFoundException;
import com.bridge360.common.validation.Validator;
import com.bridge360.company.repository.CompanyRepository;
import com.bridge360.server.RequestContext;
import com.bridge360.service.AccessGuard;
import com.bridge360.vacancy.dto.VacancyDtos.CreateVacancyRequest;
import com.bridge360.vacancy.dto.VacancyDtos.VacancyResponse;
import com.bridge360.vacancy.model.Vacancy;
import com.bridge360.vacancy.repository.VacancyRepository;
import jakarta.persistence.EntityManagerFactory;

import java.math.BigDecimal;
import java.util.List;

public class VacancyService {
    private final VacancyRepository vacancies;
    private final CompanyRepository companies;
    private final ApplicationRepository applications;
    private final EntityManagerFactory factory;

    public VacancyService(VacancyRepository vacancies, CompanyRepository companies,
                          ApplicationRepository applications, EntityManagerFactory factory) {
        this.vacancies = vacancies;
        this.companies = companies;
        this.applications = applications;
        this.factory = factory;
    }

    public VacancyResponse create(RequestContext context, CreateVacancyRequest request) {
        AccessGuard.requireCompany(context);
        Validator.requireNotBlank(request.title(), "title");
        Validator.requireNotBlank(request.specialization(), "specialization");
        Validator.requireNonNegativeInt(request.minExperienceYears(), "minExperienceYears");
        Validator.requirePositiveDecimal(request.salaryBudgetMax(), "salaryBudgetMax");
        if (!companies.existsById(context.companyId())) {
            throw new NotFoundException("COMPANY_NOT_FOUND", "Company not found");
        }
        BigDecimal salaryMax = request.salaryBudgetMax();
        BigDecimal salaryMin = request.salaryMin() == null ? salaryMax : request.salaryMin();
        if (salaryMin.compareTo(BigDecimal.ZERO) <= 0 || salaryMin.compareTo(salaryMax) > 0) {
            throw new BadRequestException("VALIDATION_ERROR", "salaryMin must be > 0 and <= salaryBudgetMax");
        }
        return factory.callInTransaction(em -> {
            Vacancy vacancy = new Vacancy(
                    context.companyId(),
                    request.title().trim(),
                    request.specialization().trim(),
                    request.minExperienceYears(),
                    salaryMin,
                    salaryMax);
            vacancies.save(em, vacancy);
            return VacancyResponse.from(vacancy);
        });
    }

    public List<VacancyResponse> list(RequestContext context) {
        if (context.role() == RequestContext.Role.COMPANY) {
            if (!companies.existsById(context.companyId())) {
                throw new NotFoundException("COMPANY_NOT_FOUND", "Company not found");
            }
            return vacancies.findByCompanyId(context.companyId()).stream()
                    .map(VacancyResponse::from).toList();
        }
        return vacancies.findAll().stream().map(VacancyResponse::from).toList();
    }

    public List<String> specializations(RequestContext context) {
        AccessGuard.requireRecruiter(context);
        return vacancies.findOpenSpecializations();
    }

    public VacancyResponse get(RequestContext context, long id) {
        Vacancy vacancy = vacancies.findById(id)
                .orElseThrow(() -> new NotFoundException("VACANCY_NOT_FOUND", "Vacancy not found"));
        if (context.role() == RequestContext.Role.COMPANY && vacancy.getCompanyId() != context.companyId()) {
            throw new ForbiddenException("FORBIDDEN", "Vacancy belongs to another company");
        }
        return VacancyResponse.from(vacancy);
    }

    public VacancyResponse close(RequestContext context, long id) {
        AccessGuard.requireRecruiter(context);
        return factory.callInTransaction(em -> {
            Vacancy vacancy = vacancies.findById(em, id)
                    .orElseThrow(() -> new NotFoundException("VACANCY_NOT_FOUND", "Vacancy not found"));
            if (vacancy.getStatus() == Vacancy.Status.CLOSED) {
                throw new ConflictException("VACANCY_CLOSED", "Vacancy is already closed");
            }
            long started = applications.countByVacancyIdAndStatus(em, id, ApplicationStatus.STARTED);
            if (started == 0) {
                throw new ConflictException("NO_STARTED_APPLICATION", "Vacancy cannot be closed without a started application");
            }
            vacancies.updateStatus(em, id, Vacancy.Status.CLOSED);
            return VacancyResponse.from(vacancy, "closed");
        });
    }
}
