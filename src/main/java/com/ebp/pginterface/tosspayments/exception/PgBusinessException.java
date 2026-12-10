package com.ebp.pginterface.tosspayments.exception;

public class PgBusinessException extends RuntimeException {

    private final String errorCode;
    private final String errorMessage;
    private final boolean retryable;
    private final PaymentErrorAction recommendedAction;

    public PgBusinessException(
            String errorCode,
            String errorMessage,
            boolean retryable,
            PaymentErrorAction recommendedAction
    ) {
        super(errorCode + ": " + errorMessage);
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.retryable = retryable;
        this.recommendedAction = recommendedAction;
    }

    public PgBusinessException(
            String errorCode,
            String errorMessage,
            boolean retryable,
            PaymentErrorAction recommendedAction,
            Throwable cause
    ) {
        super(errorCode + ": " + errorMessage, cause);
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.retryable = retryable;
        this.recommendedAction = recommendedAction;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public PaymentErrorAction getRecommendedAction() {
        return recommendedAction;
    }
}
