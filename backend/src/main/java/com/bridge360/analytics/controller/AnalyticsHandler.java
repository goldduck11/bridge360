package com.bridge360.analytics.controller;

import com.bridge360.analytics.service.AnalyticsService;
import com.bridge360.server.Request;
import com.bridge360.server.Response;

public class AnalyticsHandler {
    private final AnalyticsService service;

    public AnalyticsHandler(AnalyticsService service) {
        this.service = service;
    }

    public Response summary(Request request) {
        return Response.json(200, service.summary(request.context()));
    }

    public Response perVacancy(Request request) {
        return Response.json(200, service.perVacancy(request.context()));
    }
}