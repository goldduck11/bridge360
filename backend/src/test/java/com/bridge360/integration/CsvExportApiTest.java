package com.bridge360.integration;

import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CsvExportApiTest {
    @Test
    void exportsApplicationsAsCsvForAllowedRoles() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long vacancyId = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long candidateId = data.createCandidate("Иван", "Java", 4, "180000");
            data.propose(vacancyId, candidateId);

            HttpClientHelper.HttpResult recruiter = client.get(
                    "/api/v1/vacancies/" + vacancyId + "/applications.csv", "RECRUITER", null);
            assertThat(recruiter.status()).isEqualTo(200);
            assertThat(recruiter.body()).contains("application_id,candidate_id,candidate_name");
            assertThat(recruiter.body()).contains("Иван");
            assertThat(recruiter.body()).contains("proposed");

            assertThat(client.get("/api/v1/vacancies/" + vacancyId + "/applications.csv", "COMPANY", 1L).status())
                    .isEqualTo(200);
            assertThat(client.get("/api/v1/vacancies/" + vacancyId + "/applications.csv", "COMPANY", 2L).status())
                    .isEqualTo(403);
        }
    }
}