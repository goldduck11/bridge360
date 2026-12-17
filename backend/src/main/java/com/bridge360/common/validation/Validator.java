package com.bridge360.common.validation;

import com.bridge360.common.error.BadRequestException;

import java.math.BigDecimal;

public final class Validator {
    private Validator() {}

    public static void requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("VALIDATION_ERROR", field + " must not be blank");
        }
    }

    public static void requireNonNegativeInt(Integer value, String field) {
        if (value == null || value < 0) {
            throw new BadRequestException("VALIDATION_ERROR", field + " must be an integer >= 0");
        }
    }

    public static void requirePositiveDecimal(BigDecimal value, String field) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("VALIDATION_ERROR", field + " must be greater than 0");
        }
    }

    public static void requireId(Long value, String field) {
        if (value == null || value <= 0) {
            throw new BadRequestException("VALIDATION_ERROR", field + " must be a positive number");
        }
    }

    public static long parseId(String value, String field) {
        try {
            long id = Long.parseLong(value);
            if (id <= 0) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException exception) {
            throw new BadRequestException("VALIDATION_ERROR", field + " must be a positive number");
        }
    }
}
