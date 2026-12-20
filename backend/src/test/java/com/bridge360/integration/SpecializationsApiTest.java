package com.bridge360.integration;

import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SpecializationsApiTest {
    private static final String PATH = "/api/v1/vacancies/specializations";

    @Test
    void listsUniqueSpecializationsFromOpenVacanciesAcrossCompanies() {
        try (ApiTestServer server = ApiTestServer.start()) {
            var client = new HttpClientHelper(server.baseUrl());
            var data = new TestData(client);
            long candidate = data.createCandidate("Анна", "Python", 3, "100");
            assertThat(client.get(PATH, "RECRUITER", null).json(String[].class)).isEmpty();

            long qa = data.createVacancy(1, "Тестировщик", "QA", 1, "150");
            data.createVacancy(2, "Разработчик", "Java", 2, "200");
            data.createVacancy(1, "Стажёр", " java ", 0, "100");
            data.createVacancy(2, "Ведущий разработчик", "JAVA", 5, "300");
            var result = client.get(PATH, "RECRUITER", null);
            assertThat(result.status()).isEqualTo(200);
            assertThat(result.json(String[].class)).containsExactly("Java", "QA");

            long application = data.propose(qa, candidate);
            assertThat(data.accept(application, 1).status()).isEqualTo(200);
            assertThat(data.confirmOffer(application, 1).status()).isEqualTo(200);
            assertThat(data.start(application).status()).isEqualTo(200);
            assertThat(data.closeVacancy(qa).status()).isEqualTo(200);
            assertThat(client.get(PATH, "RECRUITER", null).json(String[].class)).containsExactly("Java");
        }
    }

    @Test
    void forbidsCompanyAccess() {
        try (ApiTestServer server = ApiTestServer.start()) {
            var client = new HttpClientHelper(server.baseUrl());
            assertThat(client.get(PATH, "COMPANY", 1L).status()).isEqualTo(403);
        }
    }
}
