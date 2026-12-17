package com.bridge360.candidate.service;

import com.bridge360.application.repository.ApplicationRepository;
import com.bridge360.candidate.dto.CandidateDtos.CandidateResponse;
import com.bridge360.candidate.dto.CandidateDtos.CreateCandidateRequest;
import com.bridge360.candidate.model.Candidate;
import com.bridge360.candidate.repository.CandidateRepository;
import com.bridge360.common.error.ForbiddenException;
import com.bridge360.common.error.NotFoundException;
import com.bridge360.common.validation.Validator;
import com.bridge360.server.RequestContext;
import com.bridge360.service.AccessGuard;
import jakarta.persistence.EntityManagerFactory;

public class CandidateService {
    private final CandidateRepository candidates;
    private final ApplicationRepository applications;
    private final EntityManagerFactory factory;

    public CandidateService(CandidateRepository candidates, ApplicationRepository applications,
                            EntityManagerFactory factory) {
        this.candidates = candidates;
        this.applications = applications;
        this.factory = factory;
    }

    public CandidateResponse create(RequestContext context, CreateCandidateRequest request) {
        AccessGuard.requireRecruiter(context);
        Validator.requireNotBlank(request.name(), "name");
        Validator.requireNotBlank(request.specialization(), "specialization");
        Validator.requireNonNegativeInt(request.experienceYears(), "experienceYears");
        Validator.requirePositiveDecimal(request.salaryExpectation(), "salaryExpectation");
        return factory.callInTransaction(em -> {
            Candidate candidate = new Candidate(
                    request.name().trim(),
                    request.email(),
                    request.specialization().trim(),
                    request.experienceYears(),
                    request.salaryExpectation());
            candidates.save(em, candidate);
            return CandidateResponse.from(candidate);
        });
    }

    public CandidateResponse get(RequestContext context, long id) {
        Candidate candidate = candidates.findById(id)
                .orElseThrow(() -> new NotFoundException("CANDIDATE_NOT_FOUND", "Candidate not found"));
        if (context.role() == RequestContext.Role.COMPANY) {
            boolean hasApplication = applications.existsByCandidateIdAndCompanyId(
                    id, context.companyId());
            if (!hasApplication) {
                throw new ForbiddenException("FORBIDDEN", "Candidate not associated with your company");
            }
        }
        return CandidateResponse.from(candidate);
    }
}
