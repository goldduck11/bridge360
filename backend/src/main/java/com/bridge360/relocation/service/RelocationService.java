package com.bridge360.relocation.service;

import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.common.error.BadRequestException;
import com.bridge360.common.error.NotFoundException;
import com.bridge360.relocation.dto.RelocationDtos.RelocationItemResponse;
import com.bridge360.relocation.dto.RelocationDtos.UpdateRelocationItemRequest;
import com.bridge360.relocation.model.RelocationItem;
import com.bridge360.relocation.repository.RelocationRepository;
import com.bridge360.server.RequestContext;
import com.bridge360.service.AccessGuard;
import jakarta.persistence.EntityManagerFactory;

import java.time.LocalDateTime;
import java.util.List;

public class RelocationService {
    private final RelocationRepository relocations;
    private final ApplicationRepository applications;
    private final EntityManagerFactory factory;

    public RelocationService(RelocationRepository relocations, ApplicationRepository applications,
                             EntityManagerFactory factory) {
        this.relocations = relocations;
        this.applications = applications;
        this.factory = factory;
    }

    public List<RelocationItemResponse> list(RequestContext context, long applicationId) {
        AccessGuard.requireRecruiter(context);
        applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("APPLICATION_NOT_FOUND", "Application not found"));
        return relocations.findByApplicationId(applicationId).stream()
                .map(RelocationItemResponse::from)
                .toList();
    }

    public RelocationItemResponse update(RequestContext context, long itemId, UpdateRelocationItemRequest request) {
        AccessGuard.requireRecruiter(context);
        if (request.completed() == null) {
            throw new BadRequestException("VALIDATION_ERROR", "completed must be true or false");
        }
        return factory.callInTransaction(em -> {
            RelocationItem item = relocations.findById(em, itemId)
                    .orElseThrow(() -> new NotFoundException("RELOCATION_ITEM_NOT_FOUND", "Relocation item not found"));
            if (item.isCompleted() == request.completed()) {
                return RelocationItemResponse.from(item);
            }
            LocalDateTime completedAt = request.completed() ? LocalDateTime.now() : null;
            relocations.updateCompleted(em, itemId, request.completed(), completedAt);
            return new RelocationItemResponse(item.getId(), item.getItemName(), request.completed());
        });
    }
}