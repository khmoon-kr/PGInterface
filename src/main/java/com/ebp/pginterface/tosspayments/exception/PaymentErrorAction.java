package com.ebp.pginterface.tosspayments.exception;

public enum PaymentErrorAction {
    NONE,
    IDEMPOTENT_LOOKUP,
    EVALUATE_RETRY,
    REINITIATE_PAYMENT,
    DEACTIVATE_PAYMENT_METHOD,
    FALLBACK_MANUAL_REFUND
}
