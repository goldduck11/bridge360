package com.bridge360.matching.controller;

import com.bridge360.common.validation.Validator;
import com.bridge360.matching.service.MatchingService;
import com.bridge360.server.Request;
import com.bridge360.server.Response;

public class MatchingHandler {
    private final MatchingService service;

    public MatchingHandler(MatchingService service) {
        this.service = service;
    }

    public Response list(Request request) {
        long vacancyId = Validator.parseId(request.pathParam("id"), "vacancyId");
        return Response.json(200, service.listMatches(request.context(), vacancyId));
    }
}
