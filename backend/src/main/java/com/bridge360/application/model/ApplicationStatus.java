package com.bridge360.application.model;

public enum ApplicationStatus {
    PROPOSED,
    ACCEPTED,
    REJECTED,
    OFFER_CONFIRMED,
    STARTED;

    public String apiValue() {
        return name().toLowerCase();
    }

    public boolean canTransitionTo(ApplicationStatus target) {
        return switch (this) {
            case PROPOSED -> target == ACCEPTED || target == REJECTED;
            case ACCEPTED -> target == OFFER_CONFIRMED;
            case OFFER_CONFIRMED -> target == STARTED;
            case REJECTED, STARTED -> false;
        };
    }
}

