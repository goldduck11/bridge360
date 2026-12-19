package com.bridge360.integration;

import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AccessControlApiTest {
    @Test
    void isolatesCompaniesAndRoles() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long vacancy1 = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long candidate1 = data.createCandidate("Иван", "Java", 4, "180000");

            assertThat(client.get("/api/v1/vacancies/" + vacancy1, "COMPANY", 2L).status()).isEqualTo(403);
            assertThat(client.get("/api/v1/vacancies/" + vacancy1 + "/applications", "COMPANY", 2L).status()).isEqualTo(403);
            assertThat(client.get("/api/v1/candidates/" + candidate1, "COMPANY", 1L).status()).isEqualTo(403);

            long applicationId = data.propose(vacancy1, candidate1);
            assertThat(client.get("/api/v1/candidates/" + candidate1, "COMPANY", 1L).status()).isEqualTo(200);
            assertThat(client.get("/api/v1/candidates/" + candidate1, "COMPANY", 2L).status()).isEqualTo(403);

            assertThat(client.post("/api/v1/applications/" + applicationId + "/accept", "RECRUITER", null, null).status())
                    .isEqualTo(403);
            assertThat(client.post("/api/v1/candidates", "COMPANY", 1L,
                    new com.bridge360.candidate.dto.CandidateDtos.CreateCandidateRequest("X", "Java", 1, BigDecimal.TEN, null)).status())
                    .isEqualTo(403);
            assertThat(client.post("/api/v1/applications", "COMPANY", 1L,
                    new com.bridge360.application.dto.ApplicationDtos.CreateApplicationRequest(vacancy1, candidate1)).status())
                    .isEqualTo(403);
            assertThat(client.post("/api/v1/applications/" + applicationId + "/accept", "COMPANY", 2L, null).status())
                    .isEqualTo(403);
            assertThat(client.post("/api/v1/applications/" + applicationId + "/confirm-offer", "RECRUITER", null, null).status())
                    .isEqualTo(403);
            assertThat(client.get("/api/v1/applications/" + applicationId + "/history", "COMPANY", 2L).status())
                    .isEqualTo(403);
            assertThat(client.get("/api/v1/applications/" + applicationId + "/relocation", "COMPANY", 1L).status())
                    .isEqualTo(403);
            assertThat(client.get("/api/v1/vacancies/" + vacancy1 + "/matches", "COMPANY", 1L).status())
                    .isEqualTo(403);
            assertThat(client.post("/api/v1/vacancies/" + vacancy1 + "/close", "COMPANY", 1L, null).status())
                    .isEqualTo(403);
        }
    }
}