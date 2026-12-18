package com.bridge360.matching.dto;

import java.math.BigDecimal;
import java.util.List;

public final class MatchingDtos {
    private MatchingDtos() {}

    public record CriterionResponse(String name, boolean passed, String explanation) {
    }

    public record MatchResponse(
            long candidateId,
            String name,
            String specialization,
            int experienceYears,
            BigDecimal salaryExpectation,
            int score,
            List<CriterionResponse> criteria) {
    }
}
