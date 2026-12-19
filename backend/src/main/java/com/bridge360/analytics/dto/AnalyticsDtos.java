package com.bridge360.analytics.dto;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record VacancyCounts(long open, long closed) {
    }

    public record ApplicationCounts(long proposed, long accepted, long rejected, long offerConfirmed, long started) {
    }

    public record AnalyticsResponse(VacancyCounts vacancies, ApplicationCounts applications) {
    }

    public record VacancyAnalyticsResponse(long vacancyId, String title, long proposals) {
    }
}