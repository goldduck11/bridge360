package com.bridge360.unit;

import com.bridge360.application.model.ApplicationStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationStatusTest {
    @Test
    void allowsOnlyDocumentedTransitions() {
        assertThat(ApplicationStatus.PROPOSED.canTransitionTo(ApplicationStatus.ACCEPTED)).isTrue();
        assertThat(ApplicationStatus.PROPOSED.canTransitionTo(ApplicationStatus.REJECTED)).isTrue();
        assertThat(ApplicationStatus.PROPOSED.canTransitionTo(ApplicationStatus.OFFER_CONFIRMED)).isFalse();
        assertThat(ApplicationStatus.ACCEPTED.canTransitionTo(ApplicationStatus.OFFER_CONFIRMED)).isTrue();
        assertThat(ApplicationStatus.ACCEPTED.canTransitionTo(ApplicationStatus.STARTED)).isFalse();
        assertThat(ApplicationStatus.OFFER_CONFIRMED.canTransitionTo(ApplicationStatus.STARTED)).isTrue();
        assertThat(ApplicationStatus.REJECTED.canTransitionTo(ApplicationStatus.ACCEPTED)).isFalse();
        assertThat(ApplicationStatus.STARTED.canTransitionTo(ApplicationStatus.OFFER_CONFIRMED)).isFalse();
    }
}