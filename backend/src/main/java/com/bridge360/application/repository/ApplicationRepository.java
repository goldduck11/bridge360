package com.bridge360.application.repository;

import com.bridge360.application.model.Application;
import com.bridge360.application.model.ApplicationStatus;
import com.bridge360.candidate.model.Candidate;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ApplicationRepository {
    private final EntityManagerFactory factory;

    public ApplicationRepository(EntityManagerFactory factory) {
        this.factory = factory;
    }

    public Application save(EntityManager em, Application application) {
        em.persist(application);
        return application;
    }

    public Optional<Application> findById(long id) {
        return factory.callInTransaction(em -> findById(em, id));
    }

    public Optional<Application> findById(EntityManager em, long id) {
        return Optional.ofNullable(em.find(Application.class, id));
    }

    public boolean existsByVacancyAndCandidate(EntityManager em, long vacancyId, long candidateId) {
        Long count = em.createQuery(
                        "select count(a) from Application a where a.vacancyId = :vacancyId and a.candidateId = :candidateId",
                        Long.class)
                .setParameter("vacancyId", vacancyId)
                .setParameter("candidateId", candidateId)
                .getSingleResult();
        return count > 0;
    }

    public void updateStatus(EntityManager em, long id, ApplicationStatus status, LocalDateTime updatedAt) {
        em.createQuery("update Application a set a.status = :status, a.updatedAt = :updatedAt where a.id = :id")
                .setParameter("status", status)
                .setParameter("updatedAt", updatedAt)
                .setParameter("id", id)
                .executeUpdate();
    }

    public List<ApplicationCandidateRow> findByVacancyIdWithCandidate(long vacancyId) {
        return factory.callInTransaction(em -> {
            @SuppressWarnings("unchecked")
            List<Object[]> rows = em.createQuery("""
                            select a, c
                            from Application a, Candidate c
                            where a.candidateId = c.id and a.vacancyId = :vacancyId
                            order by a.id
                            """)
                    .setParameter("vacancyId", vacancyId)
                    .getResultList();
            List<ApplicationCandidateRow> result = new ArrayList<>();
            for (Object[] row : rows) {
                Application application = (Application) row[0];
                Candidate candidate = (Candidate) row[1];
                result.add(new ApplicationCandidateRow(
                        application.getId(),
                        candidate.getId(),
                        candidate.getFullName(),
                        candidate.getSpecialization(),
                        candidate.getExperienceYears(),
                        candidate.getExpectedSalary(),
                        application.getStatus()));
            }
            return result;
        });
    }

    public long countByVacancyIdAndStatus(EntityManager em, long vacancyId, ApplicationStatus status) {
        return em.createQuery(
                        "select count(a) from Application a where a.vacancyId = :vacancyId and a.status = :status",
                        Long.class)
                .setParameter("vacancyId", vacancyId)
                .setParameter("status", status)
                .getSingleResult();
    }

    public boolean existsByCandidateIdAndCompanyId(long candidateId, long companyId) {
        return factory.callInTransaction(em -> {
            Long count = em.createQuery("""
                            select count(a)
                            from Application a, Vacancy v
                            where a.vacancyId = v.id and a.candidateId = :candidateId and v.companyId = :companyId
                            """, Long.class)
                    .setParameter("candidateId", candidateId)
                    .setParameter("companyId", companyId)
                    .getSingleResult();
            return count > 0;
        });
    }

    public long countByStatus(ApplicationStatus status) {
        return factory.callInTransaction(em ->
                em.createQuery("select count(a) from Application a where a.status = :status", Long.class)
                        .setParameter("status", status)
                        .getSingleResult());
    }

    public long countByStatusAndCompany(ApplicationStatus status, long companyId) {
        return factory.callInTransaction(em ->
                em.createQuery("""
                                select count(a)
                                from Application a, Vacancy v
                                where a.vacancyId = v.id and a.status = :status and v.companyId = :companyId
                                """, Long.class)
                        .setParameter("status", status)
                        .setParameter("companyId", companyId)
                        .getSingleResult());
    }

    public List<VacancyProposalCount> countProposalsByVacancy() {
        return factory.callInTransaction(em -> readProposalCounts(em,
                "SELECT v.id, v.title, COUNT(a.id) FROM vacancies v LEFT JOIN applications a ON a.vacancy_id = v.id GROUP BY v.id, v.title ORDER BY v.id"));
    }

    public List<VacancyProposalCount> countProposalsByVacancyAndCompany(long companyId) {
        return factory.callInTransaction(em -> {
            @SuppressWarnings("unchecked")
            List<Object[]> rows = em.createNativeQuery(
                            "SELECT v.id, v.title, COUNT(a.id) FROM vacancies v LEFT JOIN applications a ON a.vacancy_id = v.id WHERE v.company_id = ? GROUP BY v.id, v.title ORDER BY v.id")
                    .setParameter(1, companyId)
                    .getResultList();
            return mapProposalCounts(rows);
        });
    }

    private List<VacancyProposalCount> readProposalCounts(EntityManager em, String sql) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery(sql).getResultList();
        return mapProposalCounts(rows);
    }

    private List<VacancyProposalCount> mapProposalCounts(List<Object[]> rows) {
        List<VacancyProposalCount> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(new VacancyProposalCount(
                    ((Number) row[0]).longValue(),
                    String.valueOf(row[1]),
                    ((Number) row[2]).longValue()));
        }
        return result;
    }

    public record ApplicationCandidateRow(
            long applicationId,
            long candidateId,
            String candidateName,
            String specialization,
            int experienceYears,
            BigDecimal salaryExpectation,
            ApplicationStatus status) {
    }

    public record VacancyProposalCount(long vacancyId, String title, long proposals) {
    }
}
