package com.nebp.pginterface.v2.core.domain;

import java.util.Optional;

public record PaymentExecutionResult(
        PaymentResultStatus status,
        ReconcileState reconcileState,
        String orderId,
        String paymentKey,
        Long approvedAmount,
        Long balanceAmount,
        String savedPaymentMethodId,
        Object rawResponse,
        String unresolvedReason
) {

    public static PaymentExecutionResult approved(
            String orderId,
            String paymentKey,
            Long totalAmount,
            Long balanceAmount,
            String savedPaymentMethodId,
            Object rawResponse
    ) {
        return new PaymentExecutionResult(
                PaymentResultStatus.APPROVED,
                ReconcileState.CONFIRMED,
                orderId,
                paymentKey,
                totalAmount,
                balanceAmount,
                savedPaymentMethodId,
                rawResponse,
                null
        );
    }

    public static PaymentExecutionResult methodRegistered(String savedPaymentMethodId) {
        return new PaymentExecutionResult(
                PaymentResultStatus.METHOD_REGISTERED,
                ReconcileState.CONFIRMED,
                null,
                null,
                null,
                null,
                savedPaymentMethodId,
                null,
                null
        );
    }

    public static PaymentExecutionResult canceled(
            PaymentResultStatus cancelStatus,
            String orderId,
            String paymentKey,
            Long totalAmount,
            Long balanceAmount,
            String savedPaymentMethodId,
            Object rawResponse
    ) {
        return new PaymentExecutionResult(
                cancelStatus,
                ReconcileState.CONFIRMED,
                orderId,
                paymentKey,
                totalAmount,
                balanceAmount,
                savedPaymentMethodId,
                rawResponse,
                null
        );
    }

    public static PaymentExecutionResult unknown(
            String orderId,
            String paymentKey,
            String savedPaymentMethodId,
            String unresolvedReason
    ) {
        return new PaymentExecutionResult(
                PaymentResultStatus.UNKNOWN,
                ReconcileState.PENDING_RECONCILE,
                orderId,
                paymentKey,
                null,
                null,
                savedPaymentMethodId,
                null,
                unresolvedReason
        );
    }

    public static PaymentExecutionResult notFound(String orderId) {
        return new PaymentExecutionResult(
                PaymentResultStatus.NOT_FOUND,
                ReconcileState.CONFIRMED,
                orderId,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    public <T> Optional<T> rawResponseAs(Class<T> type) {
        if (type != null && type.isInstance(rawResponse)) {
            return Optional.of(type.cast(rawResponse));
        }
        return Optional.empty();
    }
}
