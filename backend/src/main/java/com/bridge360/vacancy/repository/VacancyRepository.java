package com.bridge360.vacancy.repository;

import com.bridge360.vacancy.model.Vacancy;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;

public class VacancyRepository {
    private final EntityManagerFactory factory;

    public VacancyRepository(EntityManagerFactory factory) {
        this.factory = factory;
    }

    public List<Vacancy> findAll() {
        return factory.callInTransaction(em ->
                em.createQuery("select v from Vacancy v order by v.id", Vacancy.class)
                        .getResultList());
    }

    public List<Vacancy> findByCompanyId(long companyId) {
        return factory.callInTransaction(em ->
                em.createQuery("select v from Vacancy v where v.companyId = :companyId order by v.id", Vacancy.class)
                        .setParameter("companyId", companyId)
                        .getResultList());
    }
}
