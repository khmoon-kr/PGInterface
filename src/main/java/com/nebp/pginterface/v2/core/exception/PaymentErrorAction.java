package com.nebp.pginterface.v2.core.exception;

public enum PaymentErrorAction {
    NONE,
    IDEMPOTENT_LOOKUP,
    EVALUATE_RETRY,
    REINITIATE_PAYMENT,
    DEACTIVATE_PAYMENT_METHOD,
    FALLBACK_MANUAL_REFUND
}
