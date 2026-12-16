package com.bridge360.application.repository;

import com.bridge360.application.model.ApplicationHistory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;

public class HistoryRepository {
    private final EntityManagerFactory factory;

    public HistoryRepository(EntityManagerFactory factory) {
        this.factory = factory;
    }

    public void save(EntityManager em, ApplicationHistory history) {
        em.persist(history);
    }

    public List<ApplicationHistory> findByApplicationId(long applicationId) {
        return factory.callInTransaction(em ->
                em.createQuery("select h from ApplicationHistory h where h.applicationId = :applicationId order by h.id", ApplicationHistory.class)
                        .setParameter("applicationId", applicationId)
                        .getResultList());
    }
}
