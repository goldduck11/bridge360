package com.bridge360.relocation.service;

import com.bridge360.common.error.NotFoundException;
import com.bridge360.common.validation.Validator;
import com.bridge360.relocation.model.RelocationItem;
import com.bridge360.relocation.repository.RelocationRepository;
import jakarta.persistence.EntityManagerFactory;

import java.time.LocalDateTime;
import java.util.List;

public class RelocationService {
    private final RelocationRepository relocationRepo;
    private final EntityManagerFactory factory;

    public RelocationService(RelocationRepository relocationRepo, EntityManagerFactory factory) {
        this.relocationRepo = relocationRepo;
        this.factory = factory;
    }

    public List<RelocationItem> getItems(long applicationId) {
        Validator.requireId(applicationId, "applicationId");
        return relocationRepo.findByApplicationId(applicationId);
    }

    public RelocationItem completeItem(long applicationId, long itemId) {
        Validator.requireId(applicationId, "applicationId");
        Validator.requireId(itemId, "itemId");

        return factory.callInTransaction(em -> {
            RelocationItem item = relocationRepo.findById(em, itemId)
                    .orElseThrow(() -> new NotFoundException("RELOCATION_ITEM_NOT_FOUND", "Relocation item not found"));

            if (item.isCompleted()) {
                return item;
            }

            LocalDateTime now = LocalDateTime.now();
            relocationRepo.updateCompleted(em, itemId, true, now);
            return relocationRepo.findById(em, itemId).orElseThrow();
        });
    }
}
