package com.bridge360.common.error;

public class ForbiddenException extends ApiException {
    public ForbiddenException(String code, String message) {
        super(403, code, message);
    }
}
