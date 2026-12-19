package com.bridge360.application.controller;

import com.bridge360.application.dto.ApplicationDtos.CreateApplicationRequest;
import com.bridge360.application.dto.ApplicationDtos.RejectRequest;
import com.bridge360.application.service.ApplicationService;
import com.bridge360.common.validation.Validator;
import com.bridge360.server.Request;
import com.bridge360.server.Response;

public class ApplicationHandler {
    private final ApplicationService service;

    public ApplicationHandler(ApplicationService service) {
        this.service = service;
    }

    public Response propose(Request request) {
        return Response.json(201, service.propose(request.context(), request.body(CreateApplicationRequest.class)));
    }

    public Response listByVacancy(Request request) {
        long vacancyId = Validator.parseId(request.pathParam("id"), "vacancyId");
        return Response.json(200, service.listByVacancy(request.context(), vacancyId));
    }

    public Response csv(Request request) {
        long vacancyId = Validator.parseId(request.pathParam("id"), "vacancyId");
        return Response.text(200, service.csv(request.context(), vacancyId), "text/csv; charset=UTF-8");
    }

    public Response accept(Request request) {
        long id = Validator.parseId(request.pathParam("id"), "applicationId");
        return Response.json(200, service.accept(request.context(), id));
    }

    public Response reject(Request request) {
        long id = Validator.parseId(request.pathParam("id"), "applicationId");
        return Response.json(200, service.reject(request.context(), id, request.body(RejectRequest.class)));
    }

    public Response confirmOffer(Request request) {
        long id = Validator.parseId(request.pathParam("id"), "applicationId");
        return Response.json(200, service.confirmOffer(request.context(), id));
    }

    public Response start(Request request) {
        long id = Validator.parseId(request.pathParam("id"), "applicationId");
        return Response.json(200, service.start(request.context(), id));
    }

    public Response history(Request request) {
        long id = Validator.parseId(request.pathParam("id"), "applicationId");
        return Response.json(200, service.history(request.context(), id));
    }
}