package com.nebp.pginterface.v2.core.domain;

public record PaymentIntentCommand(
        EbpPaymentMethodType methodType,
        PaymentExecutionMode mode,
        String paymentKey,
        String authKey,
        String customerKey,
        String savedPaymentMethodId,
        String orderId,
        String orderName,
        Long expectedAmount,
        Long amount,
        String customerEmail,
        String customerName,
        boolean chargeImmediately
) {

    public static PaymentIntentCommand payNow(
            EbpPaymentMethodType methodType,
            String paymentKey,
            String orderId,
            long expectedAmount,
            long amount
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.PAY_NOW,
                paymentKey,
                null,
                null,
                null,
                orderId,
                null,
                expectedAmount,
                amount,
                null,
                null,
                false
        );
    }

    public static PaymentIntentCommand registerMethodOnly(
            EbpPaymentMethodType methodType,
            String authKey,
            String customerKey
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.REGISTER_METHOD,
                null,
                authKey,
                customerKey,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false
        );
    }

    public static PaymentIntentCommand registerMethodAndCharge(
            EbpPaymentMethodType methodType,
            String authKey,
            String customerKey,
            String orderId,
            String orderName,
            long expectedAmount,
            long amount,
            String customerEmail,
            String customerName
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.REGISTER_METHOD,
                null,
                authKey,
                customerKey,
                null,
                orderId,
                orderName,
                expectedAmount,
                amount,
                customerEmail,
                customerName,
                true
        );
    }

    public static PaymentIntentCommand chargeSaved(
            EbpPaymentMethodType methodType,
            String savedPaymentMethodId,
            String customerKey,
            String orderId,
            String orderName,
            long expectedAmount,
            long amount,
            String customerEmail,
            String customerName
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.CHARGE_SAVED,
                null,
                null,
                customerKey,
                savedPaymentMethodId,
                orderId,
                orderName,
                expectedAmount,
                amount,
                customerEmail,
                customerName,
                false
        );
    }

    @Override
    public String toString() {
        return "PaymentIntentCommand["
                + "methodType=" + methodType
                + ", mode=" + mode
                + ", paymentKey=" + paymentKey
                + ", authKey=" + (authKey != null ? "[MASKED]" : null)
                + ", customerKey=" + customerKey
                + ", savedPaymentMethodId=" + savedPaymentMethodId
                + ", orderId=" + orderId
                + ", orderName=" + orderName
                + ", expectedAmount=" + expectedAmount
                + ", amount=" + amount
                + ", customerEmail=" + customerEmail
                + ", customerName=" + customerName
                + ", chargeImmediately=" + chargeImmediately
                + ']';
    }
}
