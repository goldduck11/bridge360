package com.bridge360.matching.service;

import com.bridge360.candidate.model.Candidate;
import com.bridge360.candidate.repository.CandidateRepository;
import com.bridge360.common.error.ConflictException;
import com.bridge360.common.error.NotFoundException;
import com.bridge360.matching.dto.MatchingDtos.CriterionResponse;
import com.bridge360.matching.dto.MatchingDtos.MatchResponse;
import com.bridge360.server.RequestContext;
import com.bridge360.service.AccessGuard;
import com.bridge360.vacancy.model.Vacancy;
import com.bridge360.vacancy.repository.VacancyRepository;

import java.util.Comparator;
import java.util.List;

public class MatchingService {
    private final VacancyRepository vacancies;
    private final CandidateRepository candidates;

    public MatchingService(VacancyRepository vacancies, CandidateRepository candidates) {
        this.vacancies = vacancies;
        this.candidates = candidates;
    }

    public List<MatchResponse> listMatches(RequestContext context, long vacancyId) {
        AccessGuard.requireRecruiter(context);
        Vacancy vacancy = vacancies.findById(vacancyId)
                .orElseThrow(() -> new NotFoundException("VACANCY_NOT_FOUND", "Vacancy not found"));
        if (vacancy.getStatus() != Vacancy.Status.OPEN) {
            throw new ConflictException("VACANCY_CLOSED", "Vacancy is closed");
        }
        return candidates.findAll().stream()
                .map(candidate -> evaluate(vacancy, candidate))
                .sorted(Comparator.comparingInt(MatchResponse::score).reversed()
                        .thenComparingLong(MatchResponse::candidateId))
                .toList();
    }

    public static MatchResponse evaluate(Vacancy vacancy, Candidate candidate) {
        boolean specializationMatches = vacancy.getSpecialization().trim()
                .equalsIgnoreCase(candidate.getSpecialization().trim());
        boolean experienceMatches = candidate.getExperienceYears() >= vacancy.getRequiredExperience();
        boolean salaryMatches = candidate.getExpectedSalary().compareTo(vacancy.getSalaryMax()) <= 0;

        int score = (specializationMatches ? 1 : 0)
                + (experienceMatches ? 1 : 0)
                + (salaryMatches ? 1 : 0);

        List<CriterionResponse> criteria = List.of(
                new CriterionResponse(
                        "specialization",
                        specializationMatches,
                        specializationMatches
                                ? "Специализация совпадает"
                                : "Специализация не совпадает: " + candidate.getSpecialization() + " != " + vacancy.getSpecialization()),
                new CriterionResponse(
                        "experience",
                        experienceMatches,
                        experienceMatches
                                ? "Опыт достаточен"
                                : "Опыта недостаточно: " + candidate.getExperienceYears() + " < " + vacancy.getRequiredExperience()),
                new CriterionResponse(
                        "salary",
                        salaryMatches,
                        salaryMatches
                                ? "Ожидания в пределах бюджета"
                                : "Ожидания превышают бюджет: " + candidate.getExpectedSalary() + " > " + vacancy.getSalaryMax()));

        return new MatchResponse(
                candidate.getId(),
                candidate.getFullName(),
                candidate.getSpecialization(),
                candidate.getExperienceYears(),
                candidate.getExpectedSalary(),
                score,
                criteria);
    }
}
