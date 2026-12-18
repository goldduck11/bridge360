package com.bridge360.application.handler;

import com.bridge360.application.dto.ApplicationDtos;
import com.bridge360.application.dto.ApplicationDtos.ProposeApplicationRequest;
import com.bridge360.application.dto.ApplicationDtos.StatusTransitionRequest;
import com.bridge360.application.service.ApplicationService;
import com.bridge360.common.validation.Validator;
import com.bridge360.server.Request;
import com.bridge360.server.RequestContext;
import com.bridge360.server.Response;

import java.util.List;

public class ApplicationHandler {
    private final ApplicationService applicationService;

    public ApplicationHandler(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    public Response propose(Request request) {
        RequestContext context = request.context();
        ProposeApplicationRequest body = request.body(ProposeApplicationRequest.class);
        var response = applicationService.propose(context, body);
        return Response.json(201, response);
    }

    public Response get(Request request) {
        long id = Validator.parseId(request.pathParam("id"), "id");
        var response = applicationService.get(id);
        return Response.json(200, response);
    }

    public Response transition(Request request) {
        RequestContext context = request.context();
        long id = Validator.parseId(request.pathParam("id"), "id");
        StatusTransitionRequest body = request.body(StatusTransitionRequest.class);
        var response = applicationService.transitionStatus(context, id, body);
        return Response.json(200, response);
    }

    public Response history(Request request) {
        long id = Validator.parseId(request.pathParam("id"), "id");
        var response = applicationService.getHistory(id);
        return Response.json(200, response);
    }

    public Response findByVacancy(Request request) {
        RequestContext context = request.context();
        long vacancyId = Validator.parseId(request.pathParam("vacancyId"), "vacancyId");
        List<?> applications = applicationService.findByVacancyId(vacancyId);
        return Response.json(200, applications);
    }
}
