package com.bridge360.vacancy.handler;

import com.bridge360.common.validation.Validator;
import com.bridge360.server.Request;
import com.bridge360.server.RequestContext;
import com.bridge360.server.Response;
import com.bridge360.vacancy.dto.VacancyDtos.CreateVacancyRequest;
import com.bridge360.vacancy.service.VacancyService;

public class VacancyHandler {
    private final VacancyService vacancyService;

    public VacancyHandler(VacancyService vacancyService) {
        this.vacancyService = vacancyService;
    }

    public Response list(Request request) {
        RequestContext context = request.context();
        var responses = vacancyService.list(context);
        return Response.json(200, responses);
    }

    public Response specializations(Request request) {
        return Response.json(200, vacancyService.specializations(request.context()));
    }

    public Response get(Request request) {
        RequestContext context = request.context();
        long id = Validator.parseId(request.pathParam("id"), "id");
        var response = vacancyService.get(context, id);
        return Response.json(200, response);
    }

    public Response create(Request request) {
        RequestContext context = request.context();
        CreateVacancyRequest body = request.body(CreateVacancyRequest.class);
        var response = vacancyService.create(context, body);
        return Response.json(201, response);
    }

    public Response close(Request request) {
        RequestContext context = request.context();
        long id = Validator.parseId(request.pathParam("id"), "id");
        var response = vacancyService.close(context, id);
        return Response.json(200, response);
    }
}
