package com.bridge360.vacancy.dto;

import com.bridge360.vacancy.model.Vacancy;

import java.math.BigDecimal;

public final class VacancyDtos {
    private VacancyDtos() {}

    public record CreateVacancyRequest(
            String title,
            String specialization,
            Integer minExperienceYears,
            BigDecimal salaryBudgetMax,
            BigDecimal salaryMin) {
    }

    public record VacancyResponse(
            long id,
            long companyId,
            String title,
            String specialization,
            int minExperienceYears,
            BigDecimal salaryBudgetMax,
            BigDecimal salaryMin,
            String status) {

        public static VacancyResponse from(Vacancy vacancy) {
            return from(vacancy, vacancy.getStatus().name().toLowerCase());
        }

        public static VacancyResponse from(Vacancy vacancy, String status) {
            return new VacancyResponse(
                    vacancy.getId(),
                    vacancy.getCompanyId(),
                    vacancy.getTitle(),
                    vacancy.getSpecialization(),
                    vacancy.getRequiredExperience(),
                    vacancy.getSalaryMax(),
                    vacancy.getSalaryMin(),
                    status);
        }
    }
}
