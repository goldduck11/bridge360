package com.bridge360.integration;

import com.bridge360.analytics.dto.AnalyticsDtos.AnalyticsResponse;
import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AnalyticsApiTest {
    @Test
    void countsCurrentStatusesForRecruiterAndCompany() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long vacancy1 = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long vacancy2 = data.createVacancy(2, "QA-инженер", "QA", 2, "150000");
            long candidate1 = data.createCandidate("Иван", "Java", 4, "180000");
            long candidate2 = data.createCandidate("Олег", "QA", 1, "230000");

            long application1 = data.propose(vacancy1, candidate1);
            data.accept(application1, 1);
            long application2 = data.propose(vacancy2, candidate2);
            data.reject(application2, 2, "Не подходит");

            AnalyticsResponse recruiter = client.get("/api/v1/analytics/summary", "RECRUITER", null)
                    .json(AnalyticsResponse.class);
            assertThat(recruiter.vacancies().open()).isEqualTo(2);
            assertThat(recruiter.vacancies().closed()).isZero();
            assertThat(recruiter.applications().accepted()).isEqualTo(1);
            assertThat(recruiter.applications().rejected()).isEqualTo(1);

            AnalyticsResponse company1 = client.get("/api/v1/analytics/summary", "COMPANY", 1L)
                    .json(AnalyticsResponse.class);
            assertThat(company1.vacancies().open()).isEqualTo(1);
            assertThat(company1.applications().accepted()).isEqualTo(1);

            AnalyticsResponse company2 = client.get("/api/v1/analytics/summary", "COMPANY", 2L)
                    .json(AnalyticsResponse.class);
            assertThat(company2.vacancies().open()).isEqualTo(1);
            assertThat(company2.applications().rejected()).isEqualTo(1);
        }
    }
}