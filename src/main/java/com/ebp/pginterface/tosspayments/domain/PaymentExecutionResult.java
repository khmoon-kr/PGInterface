package com.ebp.pginterface.tosspayments.domain;

import com.ebp.pginterface.tosspayments.dto.TossPaymentResponse;

public record PaymentExecutionResult(
        PaymentResultStatus status,
        ReconcileState reconcileState,
        String orderId,
        String paymentKey,
        Long approvedAmount,
        Long balanceAmount,
        String savedPaymentMethodId,
        TossPaymentResponse rawPayment,
        String unresolvedReason
) {

    public static PaymentExecutionResult approved(TossPaymentResponse payment, String savedPaymentMethodId) {
        return new PaymentExecutionResult(
                PaymentResultStatus.APPROVED,
                ReconcileState.CONFIRMED,
                payment.orderId(),
                payment.paymentKey(),
                payment.totalAmount(),
                payment.balanceAmount(),
                savedPaymentMethodId,
                payment,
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

    public static PaymentExecutionResult canceled(TossPaymentResponse payment) {
        PaymentResultStatus resultStatus = "PARTIAL_CANCELED".equalsIgnoreCase(payment.status())
                ? PaymentResultStatus.PARTIAL_CANCELED
                : PaymentResultStatus.CANCELED;
        return new PaymentExecutionResult(
                resultStatus,
                ReconcileState.CONFIRMED,
                payment.orderId(),
                payment.paymentKey(),
                payment.totalAmount(),
                payment.balanceAmount(),
                null,
                payment,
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
}
