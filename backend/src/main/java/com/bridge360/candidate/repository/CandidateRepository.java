package com.bridge360.candidate.repository;

import com.bridge360.candidate.model.Candidate;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Optional;

public class CandidateRepository {
    private final EntityManagerFactory factory;

    public CandidateRepository(EntityManagerFactory factory) {
        this.factory = factory;
    }

    public Candidate save(Candidate candidate) {
        return factory.callInTransaction(em -> {
            em.persist(candidate);
            return candidate;
        });
    }

    public Candidate save(EntityManager em, Candidate candidate) {
        em.persist(candidate);
        return candidate;
    }

    public Optional<Candidate> findById(long id) {
        return factory.callInTransaction(em -> findById(em, id));
    }

    public Optional<Candidate> findById(EntityManager em, long id) {
        return Optional.ofNullable(em.find(Candidate.class, id));
    }

    public List<Candidate> findAll() {
        return factory.callInTransaction(em ->
                em.createQuery("select c from Candidate c order by c.id", Candidate.class)
                        .getResultList());
    }
}
