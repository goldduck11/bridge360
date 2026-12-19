package com.bridge360.support;

import com.bridge360.application.dto.ApplicationDtos.ApplicationResponse;
import com.bridge360.application.dto.ApplicationDtos.CreateApplicationRequest;
import com.bridge360.application.dto.ApplicationDtos.RejectRequest;
import com.bridge360.candidate.dto.CandidateDtos.CandidateResponse;
import com.bridge360.candidate.dto.CandidateDtos.CreateCandidateRequest;
import com.bridge360.vacancy.dto.VacancyDtos.CreateVacancyRequest;
import com.bridge360.vacancy.dto.VacancyDtos.VacancyResponse;

import java.math.BigDecimal;

public final class TestData {
    private final HttpClientHelper client;

    public TestData(HttpClientHelper client) {
        this.client = client;
    }

    public long createVacancy(long companyId, String title, String specialization, int minExperienceYears, String salaryBudgetMax) {
        HttpClientHelper.HttpResult result = client.post("/api/v1/vacancies", "COMPANY", companyId,
                new CreateVacancyRequest(title, specialization, minExperienceYears, new BigDecimal(salaryBudgetMax), null));
        if (result.status() != 201) {
            throw new IllegalStateException("Cannot create vacancy: " + result.status() + " " + result.body());
        }
        return result.json(VacancyResponse.class).id();
    }

    public long createCandidate(String name, String specialization, int experienceYears, String salaryExpectation) {
        HttpClientHelper.HttpResult result = client.post("/api/v1/candidates", "RECRUITER", null,
                new CreateCandidateRequest(name, specialization, experienceYears, new BigDecimal(salaryExpectation), null));
        if (result.status() != 201) {
            throw new IllegalStateException("Cannot create candidate: " + result.status() + " " + result.body());
        }
        return result.json(CandidateResponse.class).id();
    }

    public long propose(long vacancyId, long candidateId) {
        HttpClientHelper.HttpResult result = proposeResult(vacancyId, candidateId);
        if (result.status() != 201) {
            throw new IllegalStateException("Cannot propose candidate: " + result.status() + " " + result.body());
        }
        return result.json(ApplicationResponse.class).id();
    }

    public HttpClientHelper.HttpResult proposeResult(long vacancyId, long candidateId) {
        return client.post("/api/v1/applications", "RECRUITER", null,
                new CreateApplicationRequest(vacancyId, candidateId));
    }

    public HttpClientHelper.HttpResult accept(long applicationId, long companyId) {
        return client.post("/api/v1/applications/" + applicationId + "/accept", "COMPANY", companyId, null);
    }

    public HttpClientHelper.HttpResult reject(long applicationId, long companyId, String reason) {
        return client.post("/api/v1/applications/" + applicationId + "/reject", "COMPANY", companyId,
                new RejectRequest(reason));
    }

    public HttpClientHelper.HttpResult confirmOffer(long applicationId, long companyId) {
        return client.post("/api/v1/applications/" + applicationId + "/confirm-offer", "COMPANY", companyId, null);
    }

    public HttpClientHelper.HttpResult start(long applicationId) {
        return client.post("/api/v1/applications/" + applicationId + "/start", "RECRUITER", null, null);
    }

    public HttpClientHelper.HttpResult closeVacancy(long vacancyId) {
        return client.post("/api/v1/vacancies/" + vacancyId + "/close", "RECRUITER", null, null);
    }
}