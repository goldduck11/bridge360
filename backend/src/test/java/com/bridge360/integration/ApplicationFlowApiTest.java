package com.bridge360.integration;

import com.bridge360.analytics.dto.AnalyticsDtos.AnalyticsResponse;
import com.bridge360.application.dto.ApplicationDtos.HistoryResponse;
import com.bridge360.relocation.dto.RelocationDtos.RelocationItemResponse;
import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.HttpClientHelper.HttpResult;
import com.bridge360.support.TestData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationFlowApiTest {
    @Test
    void completesHappyPathFromProposalToVacancyClose() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long vacancyId = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long candidateId = data.createCandidate("Иван", "Java", 4, "180000");
            long applicationId = data.propose(vacancyId, candidateId);

            assertThat(data.accept(applicationId, 1).status()).isEqualTo(200);
            assertThat(data.confirmOffer(applicationId, 1).status()).isEqualTo(200);

            HttpResult relocation = client.get("/api/v1/applications/" + applicationId + "/relocation", "RECRUITER", null);
            assertThat(relocation.status()).isEqualTo(200);
            RelocationItemResponse[] items = relocation.json(RelocationItemResponse[].class);
            assertThat(items).hasSize(4);
            assertThat(items).allMatch(item -> !item.completed());

            assertThat(client.patch("/api/v1/relocation-items/" + items[0].id(), "RECRUITER", null,
                    new com.bridge360.relocation.dto.RelocationDtos.UpdateRelocationItemRequest(true)).status()).isEqualTo(200);
            assertThat(client.patch("/api/v1/relocation-items/" + items[0].id(), "RECRUITER", null,
                    new com.bridge360.relocation.dto.RelocationDtos.UpdateRelocationItemRequest(true)).status()).isEqualTo(200);

            assertThat(data.start(applicationId).status()).isEqualTo(200);
            assertThat(data.closeVacancy(vacancyId).status()).isEqualTo(200);

            HttpResult history = client.get("/api/v1/applications/" + applicationId + "/history", "RECRUITER", null);
            assertThat(history.status()).isEqualTo(200);
            HistoryResponse[] historyItems = history.json(HistoryResponse[].class);
            assertThat(historyItems).extracting(HistoryResponse::toStatus)
                    .containsExactly("proposed", "accepted", "offer_confirmed", "started");

            HttpResult analytics = client.get("/api/v1/analytics/summary", "RECRUITER", null);
            assertThat(analytics.status()).isEqualTo(200);
            AnalyticsResponse summary = analytics.json(AnalyticsResponse.class);
            assertThat(summary.vacancies().open()).isZero();
            assertThat(summary.vacancies().closed()).isEqualTo(1);
            assertThat(summary.applications().started()).isEqualTo(1);
        }
    }

    @Test
    void rejectsInvalidTransitionsAndDuplicates() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long vacancyId = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long candidateId = data.createCandidate("Иван", "Java", 4, "180000");
            long applicationId = data.propose(vacancyId, candidateId);

            assertThat(data.proposeResult(vacancyId, candidateId).status()).isEqualTo(409);
            assertThat(data.confirmOffer(applicationId, 1).status()).isEqualTo(409);
            assertThat(data.closeVacancy(vacancyId).status()).isEqualTo(409);

            assertThat(data.accept(applicationId, 1).status()).isEqualTo(200);
            assertThat(data.accept(applicationId, 1).status()).isEqualTo(409);
            assertThat(data.confirmOffer(applicationId, 1).status()).isEqualTo(200);
            assertThat(data.confirmOffer(applicationId, 1).status()).isEqualTo(409);
        }
    }

    @Test
    void rejectsWithReasonAndKeepsChecklistEditableAfterClose() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long vacancyId = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long candidateId = data.createCandidate("Иван", "Java", 4, "180000");
            long applicationId = data.propose(vacancyId, candidateId);

            assertThat(data.reject(applicationId, 1, "  ").status()).isEqualTo(400);
            assertThat(data.reject(applicationId, 1, "Не подходит по специализации").status()).isEqualTo(200);

            HttpResult history = client.get("/api/v1/applications/" + applicationId + "/history", "RECRUITER", null);
            HistoryResponse[] historyItems = history.json(HistoryResponse[].class);
            assertThat(historyItems).anyMatch(item ->
                    "rejected".equals(item.toStatus()) && item.reason() != null && !item.reason().isBlank());

            long vacancy2 = data.createVacancy(2, "QA-инженер", "QA", 2, "150000");
            long candidate2 = data.createCandidate("Олег", "QA", 1, "230000");
            long application2 = data.propose(vacancy2, candidate2);
            assertThat(data.accept(application2, 2).status()).isEqualTo(200);
            assertThat(data.confirmOffer(application2, 2).status()).isEqualTo(200);
            assertThat(data.start(application2).status()).isEqualTo(200);
            assertThat(data.closeVacancy(vacancy2).status()).isEqualTo(200);

            HttpResult relocation = client.get("/api/v1/applications/" + application2 + "/relocation", "RECRUITER", null);
            RelocationItemResponse[] items = relocation.json(RelocationItemResponse[].class);
            assertThat(client.patch("/api/v1/relocation-items/" + items[0].id(), "RECRUITER", null,
                    new com.bridge360.relocation.dto.RelocationDtos.UpdateRelocationItemRequest(true)).status()).isEqualTo(200);

            assertThat(data.proposeResult(vacancy2, candidateId).status()).isEqualTo(409);
        }
    }
}