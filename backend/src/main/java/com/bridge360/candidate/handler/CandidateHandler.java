package com.bridge360.candidate.handler;

import com.bridge360.common.validation.Validator;
import com.bridge360.candidate.dto.CandidateDtos.CreateCandidateRequest;
import com.bridge360.server.Request;
import com.bridge360.server.RequestContext;
import com.bridge360.server.Response;
import com.bridge360.candidate.service.CandidateService;

public class CandidateHandler {
    private final CandidateService candidateService;

    public CandidateHandler(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    public Response create(Request request) {
        RequestContext context = request.context();
        CreateCandidateRequest body = request.body(CreateCandidateRequest.class);
        var response = candidateService.create(context, body);
        return Response.json(201, response);
    }

    public Response get(Request request) {
        RequestContext context = request.context();
        long id = Validator.parseId(request.pathParam("id"), "id");
        var response = candidateService.get(context, id);
        return Response.json(200, response);
    }
}
