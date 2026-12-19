package com.bridge360.relocation.controller;

import com.bridge360.common.validation.Validator;
import com.bridge360.relocation.dto.RelocationDtos.UpdateRelocationItemRequest;
import com.bridge360.relocation.service.RelocationService;
import com.bridge360.server.Request;
import com.bridge360.server.Response;

public class RelocationHandler {
    private final RelocationService service;

    public RelocationHandler(RelocationService service) {
        this.service = service;
    }

    public Response list(Request request) {
        long applicationId = Validator.parseId(request.pathParam("id"), "applicationId");
        return Response.json(200, service.list(request.context(), applicationId));
    }

    public Response update(Request request) {
        long itemId = Validator.parseId(request.pathParam("id"), "itemId");
        return Response.json(200, service.update(
                request.context(),
                itemId,
                request.body(UpdateRelocationItemRequest.class)));
    }
}