package com.nebp.pginterface.v2.provider.tosspayments.exception;

import java.util.Arrays;
import java.util.Optional;

public enum TossErrorCode {
    ALREADY_PROCESSED_PAYMENT,
    PROVIDER_ERROR,
    FAILED_INTERNAL_SYSTEM_PROCESSING,
    NOT_FOUND_PAYMENT_SESSION,
    INVALID_BILLING_KEY,
    DELETED_BILLING_KEY,
    NOT_CANCELABLE_AMOUNT,
    NOT_CANCELABLE_PAYMENT;

    public static Optional<TossErrorCode> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(value -> value.name().equals(code))
                .findFirst();
    }
}
