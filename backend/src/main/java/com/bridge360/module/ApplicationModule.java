package com.bridge360.module;

import com.bridge360.application.controller.ApplicationHandler;
import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.application.repository.HistoryRepository;
import com.bridge360.application.service.ApplicationService;
import com.bridge360.candidate.repository.CandidateRepository;
import com.bridge360.relocation.repository.RelocationRepository;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;
import com.bridge360.vacancy.repository.VacancyRepository;

public class ApplicationModule implements Module {
    @Override
    public void register(Router router, AppContext context) {
        ApplicationService service = new ApplicationService(
                new ApplicationRepository(context.entityManagerFactory()),
                new VacancyRepository(context.entityManagerFactory()),
                new CandidateRepository(context.entityManagerFactory()),
                new HistoryRepository(context.entityManagerFactory()),
                new RelocationRepository(context.entityManagerFactory()),
                context.entityManagerFactory());
        ApplicationHandler handler = new ApplicationHandler(service);

        router.add("POST", "/api/v1/applications", handler::propose);
        router.add("GET", "/api/v1/vacancies/{id}/applications", handler::listByVacancy);
        router.add("GET", "/api/v1/vacancies/{id}/applications.csv", handler::csv);
        router.add("POST", "/api/v1/applications/{id}/accept", handler::accept);
        router.add("POST", "/api/v1/applications/{id}/reject", handler::reject);
        router.add("POST", "/api/v1/applications/{id}/confirm-offer", handler::confirmOffer);
        router.add("POST", "/api/v1/applications/{id}/start", handler::start);
        router.add("GET", "/api/v1/applications/{id}/history", handler::history);
    }
}