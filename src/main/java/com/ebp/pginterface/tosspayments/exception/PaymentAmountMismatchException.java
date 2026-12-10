package com.ebp.pginterface.tosspayments.exception;

public class PaymentAmountMismatchException extends PgBusinessException {

    private final long expectedAmount;
    private final long actualAmount;

    public PaymentAmountMismatchException(long expectedAmount, long actualAmount) {
        super(
                "PAYMENT_AMOUNT_MISMATCH",
                "Expected ledger amount (" + expectedAmount + ") does not match requested amount (" + actualAmount + ")",
                false,
                PaymentErrorAction.NONE
        );
        this.expectedAmount = expectedAmount;
        this.actualAmount = actualAmount;
    }

    public PaymentAmountMismatchException(String errorMessage, long expectedAmount, long actualAmount) {
        super("PAYMENT_AMOUNT_MISMATCH", errorMessage, false, PaymentErrorAction.NONE);
        this.expectedAmount = expectedAmount;
        this.actualAmount = actualAmount;
    }

    public long getExpectedAmount() {
        return expectedAmount;
    }

    public long getActualAmount() {
        return actualAmount;
    }
}
