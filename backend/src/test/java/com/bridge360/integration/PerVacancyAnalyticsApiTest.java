package com.bridge360.integration;

import com.bridge360.analytics.dto.AnalyticsDtos.VacancyAnalyticsResponse;
import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PerVacancyAnalyticsApiTest {
    @Test
    void returnsProposalCountsPerVacancy() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long v1 = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long v2 = data.createVacancy(2, "QA-инженер", "QA", 2, "150000");
            long k1 = data.createCandidate("Иван", "Java", 4, "180000");
            long k2 = data.createCandidate("Олег", "QA", 1, "230000");
            data.propose(v1, k1);
            data.propose(v2, k2);

            HttpClientHelper.HttpResult recruiter = client.get("/api/v1/analytics/vacancies", "RECRUITER", null);
            assertThat(recruiter.status()).isEqualTo(200);
            VacancyAnalyticsResponse[] rows = recruiter.json(VacancyAnalyticsResponse[].class);
            assertThat(rows).hasSize(2);
            assertThat(rows[0].vacancyId()).isEqualTo(v1);
            assertThat(rows[0].proposals()).isEqualTo(1);
            assertThat(rows[1].vacancyId()).isEqualTo(v2);
            assertThat(rows[1].proposals()).isEqualTo(1);

            VacancyAnalyticsResponse[] company1 = client.get("/api/v1/analytics/vacancies", "COMPANY", 1L)
                    .json(VacancyAnalyticsResponse[].class);
            assertThat(company1).hasSize(1);
            assertThat(company1[0].vacancyId()).isEqualTo(v1);

            VacancyAnalyticsResponse[] company2 = client.get("/api/v1/analytics/vacancies", "COMPANY", 2L)
                    .json(VacancyAnalyticsResponse[].class);
            assertThat(company2).hasSize(1);
            assertThat(company2[0].vacancyId()).isEqualTo(v2);
        }
    }
}