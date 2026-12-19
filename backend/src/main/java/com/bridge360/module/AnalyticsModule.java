package com.bridge360.module;

import com.bridge360.analytics.controller.AnalyticsHandler;
import com.bridge360.analytics.service.AnalyticsService;
import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.company.repository.CompanyRepository;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;
import com.bridge360.vacancy.repository.VacancyRepository;

public class AnalyticsModule implements Module {
    @Override
    public void register(Router router, AppContext context) {
        AnalyticsService service = new AnalyticsService(
                new VacancyRepository(context.entityManagerFactory()),
                new ApplicationRepository(context.entityManagerFactory()),
                new CompanyRepository(context.entityManagerFactory()));
        AnalyticsHandler handler = new AnalyticsHandler(service);

        router.add("GET", "/api/v1/analytics/summary", handler::summary);
        router.add("GET", "/api/v1/analytics/vacancies", handler::perVacancy);
    }
}