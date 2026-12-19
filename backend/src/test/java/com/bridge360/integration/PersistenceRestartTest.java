package com.bridge360.integration;

import com.bridge360.analytics.dto.AnalyticsDtos.AnalyticsResponse;
import com.bridge360.application.dto.ApplicationDtos.ApplicationListItem;
import com.bridge360.application.dto.ApplicationDtos.HistoryResponse;
import com.bridge360.relocation.dto.RelocationDtos.RelocationItemResponse;
import com.bridge360.relocation.dto.RelocationDtos.UpdateRelocationItemRequest;
import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import com.bridge360.vacancy.dto.VacancyDtos.VacancyResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class PersistenceRestartTest {
    @TempDir
    Path tempDir;

    @Test
    void keepsDataAfterRestart() {
        String dbUrl = "jdbc:h2:file:" + tempDir.resolve("bridge360").toAbsolutePath() + ";MODE=PostgreSQL";
        long vacancyId;
        long applicationId;
        long firstItemId;

        try (ApiTestServer server = ApiTestServer.start(dbUrl, "update", true)) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);
            vacancyId = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long candidateId = data.createCandidate("Иван", "Java", 4, "180000");
            applicationId = data.propose(vacancyId, candidateId);

            assertThat(data.accept(applicationId, 1).status()).isEqualTo(200);
            assertThat(data.confirmOffer(applicationId, 1).status()).isEqualTo(200);

            RelocationItemResponse[] items = client.get(
                    "/api/v1/applications/" + applicationId + "/relocation", "RECRUITER", null)
                    .json(RelocationItemResponse[].class);
            assertThat(items).hasSize(4);
            firstItemId = items[0].id();
            assertThat(client.patch("/api/v1/relocation-items/" + firstItemId, "RECRUITER", null,
                    new UpdateRelocationItemRequest(true)).status()).isEqualTo(200);

            assertThat(data.start(applicationId).status()).isEqualTo(200);
            assertThat(data.closeVacancy(vacancyId).status()).isEqualTo(200);
        }

        try (ApiTestServer server = ApiTestServer.start(dbUrl, "update", false)) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());

            VacancyResponse vacancy = client.get("/api/v1/vacancies/" + vacancyId, "RECRUITER", null)
                    .json(VacancyResponse.class);
            assertThat(vacancy.status()).isEqualTo("closed");

            ApplicationListItem[] applications = client.get(
                    "/api/v1/vacancies/" + vacancyId + "/applications", "RECRUITER", null)
                    .json(ApplicationListItem[].class);
            assertThat(applications).hasSize(1);
            assertThat(applications[0].status()).isEqualTo("started");

            HistoryResponse[] history = client.get(
                    "/api/v1/applications/" + applicationId + "/history", "RECRUITER", null)
                    .json(HistoryResponse[].class);
            assertThat(history).extracting(HistoryResponse::toStatus)
                    .containsExactly("proposed", "accepted", "offer_confirmed", "started");
            assertThat(history).extracting(HistoryResponse::role)
                    .containsExactly("recruiter", "company", "company", "recruiter");

            RelocationItemResponse[] items = client.get(
                    "/api/v1/applications/" + applicationId + "/relocation", "RECRUITER", null)
                    .json(RelocationItemResponse[].class);
            assertThat(items).hasSize(4);
            assertThat(items).extracting(RelocationItemResponse::itemName)
                    .containsExactly("Разрешение на работу", "Виза", "Жильё", "Первичное обустройство");
            assertThat(items).filteredOn(RelocationItemResponse::completed).extracting(RelocationItemResponse::id)
                    .containsExactly(firstItemId);

            AnalyticsResponse summary = client.get("/api/v1/analytics/summary", "RECRUITER", null)
                    .json(AnalyticsResponse.class);
            assertThat(summary.vacancies().closed()).isEqualTo(1);
            assertThat(summary.applications().started()).isEqualTo(1);
        }
    }
}
