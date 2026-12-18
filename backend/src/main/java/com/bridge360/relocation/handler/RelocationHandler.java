package com.bridge360.relocation.handler;

import com.bridge360.common.validation.Validator;
import com.bridge360.relocation.model.RelocationItem;
import com.bridge360.relocation.service.RelocationService;
import com.bridge360.server.Request;
import com.bridge360.server.Response;

import java.util.List;

public class RelocationHandler {
    private final RelocationService relocationService;

    public RelocationHandler(RelocationService relocationService) {
        this.relocationService = relocationService;
    }

    public Response getItems(Request request) {
        long applicationId = Validator.parseId(request.pathParam("applicationId"), "applicationId");
        List<RelocationItem> items = relocationService.getItems(applicationId);
        return Response.json(200, items);
    }

    public Response completeItem(Request request) {
        long applicationId = Validator.parseId(request.pathParam("applicationId"), "applicationId");
        long itemId = Validator.parseId(request.pathParam("itemId"), "itemId");
        RelocationItem item = relocationService.completeItem(applicationId, itemId);
        return Response.json(200, item);
    }
}
