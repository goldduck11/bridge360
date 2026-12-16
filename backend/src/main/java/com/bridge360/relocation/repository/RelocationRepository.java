package com.bridge360.relocation.repository;

import com.bridge360.relocation.model.RelocationItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class RelocationRepository {
    private final EntityManagerFactory factory;

    public RelocationRepository(EntityManagerFactory factory) {
        this.factory = factory;
    }

    public void insertIfAbsent(EntityManager em, long applicationId, String itemName) {
        Long count = em.createQuery(
                        "select count(r) from RelocationItem r where r.applicationId = :applicationId and r.itemName = :itemName",
                        Long.class)
                .setParameter("applicationId", applicationId)
                .setParameter("itemName", itemName)
                .getSingleResult();
        if (count == 0) {
            em.persist(new RelocationItem(applicationId, itemName, false, null));
        }
    }

    public List<RelocationItem> findByApplicationId(long applicationId) {
        return factory.callInTransaction(em ->
                em.createQuery("select r from RelocationItem r where r.applicationId = :applicationId order by r.id", RelocationItem.class)
                        .setParameter("applicationId", applicationId)
                        .getResultList());
    }

    public Optional<RelocationItem> findById(long id) {
        return factory.callInTransaction(em -> findById(em, id));
    }

    public Optional<RelocationItem> findById(EntityManager em, long id) {
        return Optional.ofNullable(em.find(RelocationItem.class, id));
    }

    public void updateCompleted(EntityManager em, long id, boolean completed, LocalDateTime completedAt) {
        em.createQuery("update RelocationItem r set r.completed = :completed, r.completedAt = :completedAt where r.id = :id")
                .setParameter("completed", completed)
                .setParameter("completedAt", completedAt)
                .setParameter("id", id)
                .executeUpdate();
    }
}
