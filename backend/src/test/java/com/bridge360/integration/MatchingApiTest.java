package com.bridge360.integration;

import com.bridge360.matching.dto.MatchingDtos.MatchResponse;
import com.bridge360.support.ApiTestServer;
import com.bridge360.support.HttpClientHelper;
import com.bridge360.support.TestData;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MatchingApiTest {
    @Test
    void returnsExpectedScoresAndOrderForBothVacancies() {
        try (ApiTestServer server = ApiTestServer.start()) {
            HttpClientHelper client = new HttpClientHelper(server.baseUrl());
            TestData data = new TestData(client);

            long v1 = data.createVacancy(1, "Java-разработчик", "Java", 3, "200000");
            long v2 = data.createVacancy(2, "QA-инженер", "QA", 2, "150000");
            long k1 = data.createCandidate("Иван", "Java", 4, "180000");
            long k2 = data.createCandidate("Анна", "Java", 1, "190000");
            long k3 = data.createCandidate("Олег", "QA", 1, "230000");

            HttpClientHelper.HttpResult v1Result = client.get("/api/v1/vacancies/" + v1 + "/matches", "RECRUITER", null);
            assertThat(v1Result.status()).isEqualTo(200);
            MatchResponse[] v1Matches = v1Result.json(MatchResponse[].class);
            assertThat(v1Matches).extracting(MatchResponse::candidateId).containsExactly(k1, k2, k3);
            assertThat(v1Matches).extracting(MatchResponse::score).containsExactly(3, 2, 0);

            HttpClientHelper.HttpResult v2Result = client.get("/api/v1/vacancies/" + v2 + "/matches", "RECRUITER", null);
            assertThat(v2Result.status()).isEqualTo(200);
            MatchResponse[] v2Matches = v2Result.json(MatchResponse[].class);
            assertThat(v2Matches).extracting(MatchResponse::candidateId).containsExactly(k1, k3, k2);
            assertThat(v2Matches).extracting(MatchResponse::score).containsExactly(1, 1, 0);
        }
    }
}