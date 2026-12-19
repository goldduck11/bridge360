package com.bridge360.application.dto;

import com.bridge360.application.model.Application;
import com.bridge360.application.model.ApplicationHistory;
import com.bridge360.application.model.ApplicationStatus;

import java.time.LocalDateTime;
import java.util.List;

public final class ApplicationDtos {
    private ApplicationDtos() {}

    public record ProposeApplicationRequest(
            long vacancyId,
            long candidateId) {
    }

    public record StatusTransitionRequest(
            String toStatus,
            String role,
            String reason) {
    }

    public record ApplicationResponse(
            long id,
            long vacancyId,
            long candidateId,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        public static ApplicationResponse from(Application application) {
            return new ApplicationResponse(
                    application.getId(),
                    application.getVacancyId(),
                    application.getCandidateId(),
                    application.getStatus().apiValue(),
                    application.getCreatedAt(),
                    application.getUpdatedAt());
        }
    }

    public record HistoryEntry(
            long id,
            long applicationId,
            String fromStatus,
            String toStatus,
            String role,
            String reason,
            LocalDateTime createdAt) {

        public static HistoryEntry from(ApplicationHistory history) {
            return new HistoryEntry(
                    history.getId(),
                    history.getApplicationId(),
                    history.getFromStatus() != null ? history.getFromStatus().apiValue() : null,
                    history.getToStatus().apiValue(),
                    history.getRole(),
                    history.getReason(),
                    history.getCreatedAt());
        }
    }

    public record HistoryResponse(
            long applicationId,
            String currentStatus,
            List<HistoryEntry> entries) {

        public static HistoryResponse from(long applicationId, ApplicationStatus currentStatus,
                                           List<ApplicationHistory> histories) {
            List<HistoryEntry> entries = histories.stream()
                    .map(HistoryEntry::from)
                    .toList();
            return new HistoryResponse(applicationId, currentStatus.apiValue(), entries);
        }
    }

    public record VacancyApplicationList(
            long vacancyId,
            String vacancyTitle,
            List<ApplicationResponse> applications) {
    }
}
