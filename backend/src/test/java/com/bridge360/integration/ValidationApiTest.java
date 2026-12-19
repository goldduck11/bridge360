package com.bridge360.integration;

import com.bridge360.application.dto.ApplicationDtos.HistoryResponse;
import com.bridge360.candidate.dto.CandidateDtos.CreateCandidateRequest;
import com.bridge360.relocation.dto.RelocationDtos.RelocationItemResponse;
import com.bridge360.relocation.dto.RelocationDtos.UpdateRelocationItemRequest;
import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import com.bridge360.vacancy.dto.VacancyDtos.CreateVacancyRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationApiTest {
    @Test
    void rejectsInvalidRequiredFieldsAndHeaders() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());

            assertThat(client.post("/api/v1/vacancies", "COMPANY", 1L,
                    new CreateVacancyRequest(" ", "Java", 3, new BigDecimal("200000"), null)).status())
                    .isEqualTo(400);
            assertThat(client.post("/api/v1/vacancies", "COMPANY", 1L,
                    new CreateVacancyRequest("Java-разработчик", " ", 3, new BigDecimal("200000"), null)).status())
                    .isEqualTo(400);
            assertThat(client.post("/api/v1/vacancies", "COMPANY", 1L,
                    new CreateVacancyRequest("Java-разработчик", "Java", -1, new BigDecimal("200000"), null)).status())
                    .isEqualTo(400);
            assertThat(client.post("/api/v1/vacancies", "COMPANY", 1L,
                    new CreateVacancyRequest("Java-разработчик", "Java", 3, BigDecimal.ZERO, null)).status())
                    .isEqualTo(400);

            assertThat(client.post("/api/v1/candidates", "RECRUITER", null,
                    new CreateCandidateRequest("", "Java", 4, new BigDecimal("180000"), null)).status())
                    .isEqualTo(400);
            assertThat(client.post("/api/v1/candidates", "RECRUITER", null,
                    new CreateCandidateRequest("Иван", " ", 4, new BigDecimal("180000"), null)).status())
                    .isEqualTo(400);
            assertThat(client.post("/api/v1/candidates", "RECRUITER", null,
                    new CreateCandidateRequest("Иван", "Java", -1, new BigDecimal("180000"), null)).status())
                    .isEqualTo(400);
            assertThat(client.post("/api/v1/candidates", "RECRUITER", null,
                    new CreateCandidateRequest("Иван", "Java", 4, BigDecimal.ZERO, null)).status())
                    .isEqualTo(400);

            assertThat(client.get("/api/v1/vacancies", "ADMIN", null).status()).isEqualTo(400);
            assertThat(client.get("/api/v1/vacancies", "COMPANY", null).status()).isEqualTo(400);
            assertThat(client.get("/api/v1/vacancies/999", "RECRUITER", null).status()).isEqualTo(404);
        }
    }

    @Test
    void forbidsStatusChangesAndProposalsAfterVacancyClosed() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long vacancyId = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long candidate1 = data.createCandidate("Иван", "Java", 4, "180000");
            long candidate2 = data.createCandidate("Пётр", "Java", 4, "180000");

            long application1 = data.propose(vacancyId, candidate1);
            long application2 = data.propose(vacancyId, candidate2);

            assertThat(data.accept(application1, 1).status()).isEqualTo(200);
            assertThat(data.confirmOffer(application1, 1).status()).isEqualTo(200);
            assertThat(data.start(application1).status()).isEqualTo(200);
            assertThat(data.closeVacancy(vacancyId).status()).isEqualTo(200);

            assertThat(data.accept(application2, 1).status()).isEqualTo(409);
            assertThat(data.reject(application2, 1, "Причина").status()).isEqualTo(409);
            assertThat(data.proposeResult(vacancyId, candidate1).status()).isEqualTo(409);

            HistoryResponse[] history = client.get(
                    "/api/v1/applications/" + application1 + "/history", "RECRUITER", null)
                    .json(HistoryResponse[].class);
            assertThat(history).hasSize(4);

            RelocationItemResponse[] items = client.get(
                    "/api/v1/applications/" + application1 + "/relocation", "RECRUITER", null)
                    .json(RelocationItemResponse[].class);
            assertThat(items).hasSize(4);
            assertThat(client.patch("/api/v1/relocation-items/" + items[0].id(), "RECRUITER", null,
                    new UpdateRelocationItemRequest(true)).status()).isEqualTo(200);
        }
    }
}
