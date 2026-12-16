package com.bridge360.company.repository;

import com.bridge360.company.model.Company;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Optional;

public class CompanyRepository {
    private final EntityManagerFactory factory;

    public CompanyRepository(EntityManagerFactory factory) {
        this.factory = factory;
    }

    public List<Company> findAll() {
        return factory.callInTransaction(em ->
                em.createQuery("select c from Company c order by c.id", Company.class)
                        .getResultList());
    }

    public Optional<Company> findById(long id) {
        return factory.callInTransaction(em -> Optional.ofNullable(em.find(Company.class, id)));
    }

    public Optional<Company> findByName(String name) {
        return factory.callInTransaction(em ->
                em.createQuery("select c from Company c where c.name = :name", Company.class)
                        .setParameter("name", name)
                        .getResultStream()
                        .findFirst());
    }

    public boolean existsById(long id) {
        return findById(id).isPresent();
    }

    public Company save(Company company) {
        return factory.callInTransaction(em -> {
            em.persist(company);
            return company;
        });
    }
}
