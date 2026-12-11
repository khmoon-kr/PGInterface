package com.nebp.pginterface.v2.core.exception;

/**
 * PG 연동 계층에서 발생하는 비즈니스 오류를 공통 도메인 예외로 추상화한 런타임 예외입니다.
 *
 * <p>오류 코드, 메시지, 재시도 가능 여부({@code retryable}) 및 호출 측 권장 후속 조치
 * ({@link PaymentErrorAction})를 함께 제공합니다.
 */
public class PgBusinessException extends RuntimeException {

    private final String errorCode;
    private final String errorMessage;
    private final boolean retryable;
    private final PaymentErrorAction recommendedAction;

    /**
     * 원인 예외 없이 비즈니스 예외를 생성합니다.
     *
     * @param errorCode 오류 코드
     * @param errorMessage 오류 설명 메시지
     * @param retryable 재시도 가능 여부
     * @param recommendedAction 호출자 권장 후속 조치
     */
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

    /**
     * 하위 원인 예외를 포함해 비즈니스 예외를 생성합니다.
     *
     * @param errorCode 오류 코드
     * @param errorMessage 오류 설명 메시지
     * @param retryable 재시도 가능 여부
     * @param recommendedAction 호출자 권장 후속 조치
     * @param cause 원인이 된 하위 예외
     */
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

    /**
     * 표준화된 오류 코드를 반환합니다.
     *
     * @return 오류 코드 문자열
     */
    public String getErrorCode() {
        return errorCode;
    }

    /**
     * 오류 상세 메시지를 반환합니다.
     *
     * @return 오류 메시지 문자열
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * 동일 요청의 재시도 가능 여부를 반환합니다.
     *
     * @return 재시도 가능하면 {@code true}
     */
    public boolean isRetryable() {
        return retryable;
    }

    /**
     * 호출 서비스에 권장되는 후속 조치를 반환합니다.
     *
     * @return 권장 후속 조치 {@link PaymentErrorAction}
     */
    public PaymentErrorAction getRecommendedAction() {
        return recommendedAction;
    }
}
