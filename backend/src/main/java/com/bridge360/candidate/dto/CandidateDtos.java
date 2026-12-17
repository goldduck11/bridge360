package com.bridge360.candidate.dto;

import com.bridge360.candidate.model.Candidate;

import java.math.BigDecimal;

public final class CandidateDtos {
    private CandidateDtos() {}

    public record CreateCandidateRequest(
            String name,
            String specialization,
            Integer experienceYears,
            BigDecimal salaryExpectation,
            String email) {
    }

    public record CandidateResponse(
            long id,
            String name,
            String email,
            String specialization,
            int experienceYears,
            BigDecimal salaryExpectation) {

        public static CandidateResponse from(Candidate candidate) {
            return new CandidateResponse(
                    candidate.getId(),
                    candidate.getFullName(),
                    candidate.getEmail(),
                    candidate.getSpecialization(),
                    candidate.getExperienceYears(),
                    candidate.getExpectedSalary());
        }
    }
}
