package com.bridge360.vacancy.module;

import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.company.repository.CompanyRepository;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;
import com.bridge360.vacancy.handler.VacancyHandler;
import com.bridge360.vacancy.repository.VacancyRepository;
import com.bridge360.vacancy.service.VacancyService;

public class VacancyModule implements com.bridge360.module.Module {
    @Override
    public void register(Router router, AppContext context) {
        var vacancies = new VacancyRepository(context.entityManagerFactory());
        var companies = new CompanyRepository(context.entityManagerFactory());
        var applications = new ApplicationRepository(context.entityManagerFactory());
        var service = new VacancyService(vacancies, companies, applications, context.entityManagerFactory());
        var handler = new VacancyHandler(service);

        router.add("GET", "/api/v1/vacancies", handler::list);
        router.add("GET", "/api/v1/vacancies/specializations", handler::specializations);
        router.add("GET", "/api/v1/vacancies/{id}", handler::get);
        router.add("POST", "/api/v1/vacancies", handler::create);
        router.add("POST", "/api/v1/vacancies/{id}/close", handler::close);
    }
}
