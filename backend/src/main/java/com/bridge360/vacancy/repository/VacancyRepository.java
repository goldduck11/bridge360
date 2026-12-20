package com.bridge360.vacancy.repository;

import com.bridge360.vacancy.model.Vacancy;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Optional;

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

    public List<String> findOpenSpecializations() {
        return factory.callInTransaction(em ->
                em.createQuery("""
                        select trim(v.specialization) from Vacancy v
                        where v.id in (
                            select min(o.id) from Vacancy o
                            where o.status = :status and trim(o.specialization) <> ''
                            group by lower(trim(o.specialization))
                        )
                        order by lower(trim(v.specialization))
                        """, String.class)
                        .setParameter("status", Vacancy.Status.OPEN)
                        .getResultList());
    }

    public List<Vacancy> findByCompanyId(long companyId) {
        return factory.callInTransaction(em ->
                em.createQuery("select v from Vacancy v where v.companyId = :companyId order by v.id", Vacancy.class)
                        .setParameter("companyId", companyId)
                        .getResultList());
    }

    public Optional<Vacancy> findById(long id) {
        return factory.callInTransaction(em -> findById(em, id));
    }

    public Optional<Vacancy> findById(EntityManager em, long id) {
        return Optional.ofNullable(em.find(Vacancy.class, id));
    }

    public Vacancy save(EntityManager em, Vacancy vacancy) {
        em.persist(vacancy);
        return vacancy;
    }

    public void updateStatus(EntityManager em, long id, Vacancy.Status status) {
        em.createQuery("update Vacancy v set v.status = :status where v.id = :id")
                .setParameter("status", status)
                .setParameter("id", id)
                .executeUpdate();
    }

    public long countByStatus(Vacancy.Status status) {
        return factory.callInTransaction(em ->
                em.createQuery("select count(v) from Vacancy v where v.status = :status", Long.class)
                        .setParameter("status", status)
                        .getSingleResult());
    }

    public long countByStatusAndCompany(Vacancy.Status status, long companyId) {
        return factory.callInTransaction(em ->
                em.createQuery("select count(v) from Vacancy v where v.status = :status and v.companyId = :companyId", Long.class)
                        .setParameter("status", status)
                        .setParameter("companyId", companyId)
                        .getSingleResult());
    }
}
