package com.bridge360.candidate.module;

import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.candidate.handler.CandidateHandler;
import com.bridge360.candidate.repository.CandidateRepository;
import com.bridge360.candidate.service.CandidateService;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;

public class CandidateModule implements com.bridge360.module.Module {
    @Override
    public void register(Router router, AppContext context) {
        var candidates = new CandidateRepository(context.entityManagerFactory());
        var applications = new ApplicationRepository(context.entityManagerFactory());
        var service = new CandidateService(candidates, applications, context.entityManagerFactory());
        var handler = new CandidateHandler(service);

        router.add("POST", "/api/v1/candidates", handler::create);
        router.add("GET", "/api/v1/candidates/{id}", handler::get);
    }
}
