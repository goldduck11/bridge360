package com.bridge360.common.error;

public class NotFoundException extends ApiException {
    public NotFoundException(String code, String message) {
        super(404, code, message);
    }
}
