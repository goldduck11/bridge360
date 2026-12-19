package com.bridge360.application.dto;

import com.bridge360.application.model.Application;
import com.bridge360.application.model.ApplicationHistory;

import java.math.BigDecimal;

public final class ApplicationDtos {
    private ApplicationDtos() {}

    public record CreateApplicationRequest(Long vacancyId, Long candidateId) {
    }

    public record RejectRequest(String reason) {
    }

    public record ApplicationResponse(long id, long vacancyId, long candidateId, String status) {
        public static ApplicationResponse from(Application application) {
            return new ApplicationResponse(
                    application.getId(),
                    application.getVacancyId(),
                    application.getCandidateId(),
                    application.getStatus().apiValue());
        }
    }

    public record ApplicationListItem(
            long applicationId,
            long candidateId,
            String candidateName,
            String specialization,
            int experienceYears,
            BigDecimal salaryExpectation,
            String status) {
    }

    public record HistoryResponse(
            String fromStatus,
            String toStatus,
            String role,
            String reason,
            String createdAt) {

        public static HistoryResponse from(ApplicationHistory history) {
            return new HistoryResponse(
                    history.getFromStatus() == null ? null : history.getFromStatus().apiValue(),
                    history.getToStatus().apiValue(),
                    history.getRole(),
                    history.getReason(),
                    history.getCreatedAt().toString());
        }
    }
}