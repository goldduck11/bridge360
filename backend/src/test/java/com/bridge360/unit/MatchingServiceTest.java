package com.bridge360.unit;

import com.bridge360.candidate.model.Candidate;
import com.bridge360.matching.dto.MatchingDtos.MatchResponse;
import com.bridge360.matching.service.MatchingService;
import com.bridge360.vacancy.model.Vacancy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MatchingServiceTest {
    @Test
    void calculatesScoresForJavaVacancy() {
        Vacancy vacancy = vacancy("Java", 3, "200000");
        Candidate ivan = candidate(1, "Иван", "Java", 4, "180000");
        Candidate anna = candidate(2, "Анна", "Java", 1, "190000");
        Candidate oleg = candidate(3, "Олег", "QA", 1, "230000");

        assertThat(MatchingService.evaluate(vacancy, ivan).score()).isEqualTo(3);
        assertThat(MatchingService.evaluate(vacancy, anna).score()).isEqualTo(2);
        assertThat(MatchingService.evaluate(vacancy, oleg).score()).isEqualTo(0);
    }

    @Test
    void calculatesScoresForQaVacancyWithTie() {
        Vacancy vacancy = vacancy("QA", 2, "150000");
        Candidate ivan = candidate(1, "Иван", "Java", 4, "180000");
        Candidate anna = candidate(2, "Анна", "Java", 1, "190000");
        Candidate oleg = candidate(3, "Олег", "QA", 1, "230000");

        assertThat(MatchingService.evaluate(vacancy, ivan).score()).isEqualTo(1);
        assertThat(MatchingService.evaluate(vacancy, anna).score()).isEqualTo(0);
        assertThat(MatchingService.evaluate(vacancy, oleg).score()).isEqualTo(1);
    }

    @Test
    void comparesSpecializationIgnoringCaseAndSpacesAndAcceptsBoundaries() {
        MatchResponse result = MatchingService.evaluate(
                vacancy(" Java ", 3, "200000"),
                candidate(1, "Иван", "  java  ", 3, "200000"));

        assertThat(result.score()).isEqualTo(3);
        assertThat(result.criteria()).allMatch(c -> c.passed());
    }

    @Test
    void explainsEveryCriterion() {
        MatchResponse result = MatchingService.evaluate(
                vacancy("Java", 3, "200000"),
                candidate(1, "Анна", "Java", 1, "190000"));

        assertThat(result.criteria()).hasSize(3);
        assertThat(result.criteria()).extracting(c -> c.name()).containsExactly("specialization", "experience", "salary");
        assertThat(result.criteria()).extracting(c -> c.passed()).containsExactly(true, false, true);
    }

    private static Vacancy vacancy(String specialization, int requiredExperience, String salaryMax) {
        return new Vacancy(1, "Vacancy", specialization, requiredExperience, new BigDecimal(salaryMax), new BigDecimal(salaryMax));
    }

    private static Candidate candidate(long id, String name, String specialization, int experience, String salary) {
        return new Candidate(id, name, null, specialization, experience, new BigDecimal(salary));
    }
}