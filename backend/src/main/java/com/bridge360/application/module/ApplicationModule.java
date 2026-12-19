package com.bridge360.application.module;

import com.bridge360.application.handler.ApplicationHandler;
import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.application.repository.HistoryRepository;
import com.bridge360.application.service.ApplicationService;
import com.bridge360.relocation.handler.RelocationHandler;
import com.bridge360.relocation.repository.RelocationRepository;
import com.bridge360.relocation.service.RelocationService;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;
import com.bridge360.vacancy.repository.VacancyRepository;

public class ApplicationModule implements com.bridge360.module.Module {
    @Override
    public void register(Router router, AppContext context) {
        var applications = new ApplicationRepository(context.entityManagerFactory());
        var historyRepo = new HistoryRepository(context.entityManagerFactory());
        var vacancies = new VacancyRepository(context.entityManagerFactory());
        var relocationRepo = new RelocationRepository(context.entityManagerFactory());

        var applicationService = new ApplicationService(applications, historyRepo, vacancies, context.entityManagerFactory());
        var applicationHandler = new ApplicationHandler(applicationService);

        var relocationService = new RelocationService(relocationRepo, context.entityManagerFactory());
        var relocationHandler = new RelocationHandler(relocationService);

        // Application endpoints
        router.add("POST", "/api/v1/applications", applicationHandler::propose);
        router.add("GET", "/api/v1/applications/{id}", applicationHandler::get);
        router.add("POST", "/api/v1/applications/{id}/transition", applicationHandler::transition);
        router.add("GET", "/api/v1/applications/{id}/history", applicationHandler::history);

        // Application list by vacancy
        router.add("GET", "/api/v1/vacancies/{vacancyId}/applications", applicationHandler::findByVacancy);

        // Relocation endpoints
        router.add("GET", "/api/v1/applications/{applicationId}/relocation", relocationHandler::getItems);
        router.add("POST", "/api/v1/applications/{applicationId}/relocation/{itemId}/complete", relocationHandler::completeItem);
    }
}
