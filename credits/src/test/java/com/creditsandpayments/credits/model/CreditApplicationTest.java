package com.creditsandpayments.credits.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Creation rules of {@link CreditApplication} and the transitions of {@link ApplicationStatus}.
 */
class CreditApplicationTest {

    private static final UUID CUSTOMER_ID = UUID.fromString("019b0a3c-5e2f-7a10-8b3d-4c5e6f708192");
    private static final Instant NOW = Instant.parse("2026-12-13T19:00:00Z");

    @Test
    void submitStartsUnderReviewAtTheInitialVersion() {
        CreditApplication application = CreditApplication.submit(CUSTOMER_ID, new BigDecimal("100000.00"), 12, NOW);

        assertThat(application.id().version()).isEqualTo(7);
        assertThat(application.status()).isEqualTo(ApplicationStatus.UNDER_REVIEW);
        assertThat(application.version()).isEqualTo(CreditApplication.INITIAL_VERSION);
        assertThat(application.createdAt()).isEqualTo(NOW);
        assertThat(application.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void onlyAnApplicationUnderReviewIsOpenForDecision() {
        assertThat(ApplicationStatus.UNDER_REVIEW.isOpenForDecision()).isTrue();
        assertThat(ApplicationStatus.APPROVED.isOpenForDecision()).isFalse();
        assertThat(ApplicationStatus.REJECTED.isOpenForDecision()).isFalse();
        assertThat(ApplicationStatus.CANCELLED.isOpenForDecision()).isFalse();
    }

    @Test
    void customerCanCancelUntilDisbursementEvenAfterApproval() {
        assertThat(ApplicationStatus.UNDER_REVIEW.canBeCancelled()).isTrue();
        assertThat(ApplicationStatus.APPROVED.canBeCancelled()).isTrue();
        assertThat(ApplicationStatus.REJECTED.canBeCancelled()).isFalse();
        assertThat(ApplicationStatus.CANCELLED.canBeCancelled()).isFalse();
    }

    @Test
    void rejectedAndCancelledAreTerminal() {
        assertThat(ApplicationStatus.REJECTED.isTerminal()).isTrue();
        assertThat(ApplicationStatus.CANCELLED.isTerminal()).isTrue();
        assertThat(ApplicationStatus.UNDER_REVIEW.isTerminal()).isFalse();
        assertThat(ApplicationStatus.APPROVED.isTerminal()).isFalse();
    }
}
