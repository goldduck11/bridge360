package com.bridge360.common.error;

public record ErrorResponse(String code, String message, Object details) {
}
