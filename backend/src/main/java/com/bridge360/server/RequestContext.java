package com.bridge360.server;

import com.bridge360.common.error.BadRequestException;

public record RequestContext(Role role, Long companyId) {
    public enum Role { RECRUITER, COMPANY }

    public static RequestContext from(Request request) {
        String roleHeader = request.header("X-Role");
        if (roleHeader == null || roleHeader.isBlank()) {
            throw new BadRequestException("MISSING_ROLE", "X-Role header is required");
        }
        Role role;
        try {
            role = Role.valueOf(roleHeader.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("INVALID_ROLE", "X-Role must be RECRUITER or COMPANY");
        }
        Long companyId = null;
        if (role == Role.COMPANY) {
            String companyHeader = request.header("X-Company-Id");
            if (companyHeader == null || companyHeader.isBlank()) {
                throw new BadRequestException("MISSING_COMPANY", "X-Company-Id header is required for COMPANY");
            }
            try {
                companyId = Long.parseLong(companyHeader.trim());
                if (companyId <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                throw new BadRequestException("INVALID_COMPANY", "X-Company-Id must be a positive number");
            }
        }
        return new RequestContext(role, companyId);
    }
}
