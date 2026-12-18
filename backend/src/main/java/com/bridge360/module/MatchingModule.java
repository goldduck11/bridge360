package com.bridge360.module;

import com.bridge360.candidate.repository.CandidateRepository;
import com.bridge360.matching.controller.MatchingHandler;
import com.bridge360.matching.service.MatchingService;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;
import com.bridge360.vacancy.repository.VacancyRepository;

public class MatchingModule implements Module {
    @Override
    public void register(Router router, AppContext context) {
        MatchingService service = new MatchingService(
                new VacancyRepository(context.entityManagerFactory()),
                new CandidateRepository(context.entityManagerFactory()));
        MatchingHandler handler = new MatchingHandler(service);

        router.add("GET", "/api/v1/vacancies/{id}/matches", handler::list);
    }
}