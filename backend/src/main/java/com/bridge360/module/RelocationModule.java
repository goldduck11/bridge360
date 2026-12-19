package com.bridge360.module;

import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.relocation.controller.RelocationHandler;
import com.bridge360.relocation.repository.RelocationRepository;
import com.bridge360.relocation.service.RelocationService;
import com.bridge360.server.AppContext;
import com.bridge360.server.Router;

public class RelocationModule implements Module {
    @Override
    public void register(Router router, AppContext context) {
        RelocationService service = new RelocationService(
                new RelocationRepository(context.entityManagerFactory()),
                new ApplicationRepository(context.entityManagerFactory()),
                context.entityManagerFactory());
        RelocationHandler handler = new RelocationHandler(service);

        router.add("GET", "/api/v1/applications/{id}/relocation", handler::list);
        router.add("PATCH", "/api/v1/relocation-items/{id}", handler::update);
    }
}