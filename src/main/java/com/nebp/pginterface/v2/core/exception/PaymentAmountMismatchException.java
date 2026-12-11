package com.nebp.pginterface.v2.core.exception;

/**
 * 호스트 원장의 기대 결제 금액과 요청 금액 또는 PG 응답 승인 금액이 일치하지 않을 때 발생하는
 * 검증 예외입니다.
 *
 * <p>원장 위변조·금액 불일치를 차단하기 위해 PG 승인 API 호출 전후에 발생하며, 재시도는 허용하지 않습니다.
 */
public class PaymentAmountMismatchException extends PgBusinessException {

    private final long expectedAmount;
    private final long actualAmount;

    /**
     * 기본 오류 메시지와 함께 기대 금액·실제 금액 불일치 예외를 생성합니다.
     *
     * @param expectedAmount 원장에 기록된 기대 금액
     * @param actualAmount 요청되었거나 PG가 응답한 실제 금액
     */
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

    /**
     * 사용자 지정 오류 메시지와 함께 금액 불일치 예외를 생성합니다.
     *
     * @param errorMessage 상세 오류 메시지
     * @param expectedAmount 원장에 기록된 기대 금액
     * @param actualAmount 요청되었거나 PG가 응답한 실제 금액
     */
    public PaymentAmountMismatchException(String errorMessage, long expectedAmount, long actualAmount) {
        super("PAYMENT_AMOUNT_MISMATCH", errorMessage, false, PaymentErrorAction.NONE);
        this.expectedAmount = expectedAmount;
        this.actualAmount = actualAmount;
    }

    /**
     * 원장 기준 기대 금액을 반환합니다.
     *
     * @return 기대 금액
     */
    public long getExpectedAmount() {
        return expectedAmount;
    }

    /**
     * 요청되었거나 PG에서 응답한 실제 금액을 반환합니다.
     *
     * @return 실제 금액
     */
    public long getActualAmount() {
        return actualAmount;
    }
}
