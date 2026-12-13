package com.creditsandpayments.credits.model;

/**
 * Lifecycle of a credit application and the transitions each state allows.
 *
 * <p>{@code REJECTED} and {@code CANCELLED} are terminal: nothing leaves them.
 * The customer can cancel until the money is disbursed, so also after approval.</p>
 */
public enum ApplicationStatus {

    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    CANCELLED;

    /**
     * Whether an evaluator can approve or reject, and the customer can still change amount and term.
     */
    public boolean isOpenForDecision() {
        return this == UNDER_REVIEW;
    }

    public boolean canBeCancelled() {
        return this == UNDER_REVIEW || this == APPROVED;
    }

    public boolean isTerminal() {
        return this == REJECTED || this == CANCELLED;
    }
}
