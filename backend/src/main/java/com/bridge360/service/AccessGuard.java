package com.bridge360.service;

import com.bridge360.common.error.ForbiddenException;
import com.bridge360.server.RequestContext;
import com.bridge360.vacancy.model.Vacancy;

public final class AccessGuard {
    private AccessGuard() {}

    public static void requireRecruiter(RequestContext context) {
        if (context.role() != RequestContext.Role.RECRUITER) {
            throw new ForbiddenException("FORBIDDEN", "Recruiter role required");
        }
    }

    public static void requireCompany(RequestContext context) {
        if (context.role() != RequestContext.Role.COMPANY) {
            throw new ForbiddenException("FORBIDDEN", "Company role required");
        }
    }

    public static void requireCompanyOwns(RequestContext context, Vacancy vacancy) {
        requireCompany(context);
        if (vacancy.getCompanyId() != context.companyId()) {
            throw new ForbiddenException("FORBIDDEN", "Vacancy belongs to another company");
        }
    }
}
