package com.nebp.pginterface.v2.provider.tosspayments.exception;

import org.springframework.http.HttpStatusCode;

/**
 * 토스페이먼츠 REST API 호출 중 HTTP 4xx 또는 5xx 오류 응답을 수신했을 때 발생하는 예외입니다.
 *
 * <p>HTTP 상태 코드와 함께 토스페이먼츠 응답 본문의 {@code code}·{@code message}를 보존하여
 * 상위 어댑터가 5xx 미확정 처리, 멱등 조회, 4xx 비즈니스 예외 매핑을 수행할 수 있게 합니다.
 */
public class TossPaymentsApiException extends RuntimeException {

    private final HttpStatusCode httpStatus;
    private final String errorCode;
    private final String errorMessage;

    /**
     * HTTP 상태 코드와 토스페이먼츠 에러 코드·메시지를 담아 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 토스페이먼츠 에러 코드(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 상세 메시지
     */
    public TossPaymentsApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        super("TossPayments API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    /**
     * PG가 반환한 HTTP 상태 코드를 반환합니다.
     *
     * @return HTTP 상태 코드
     */
    public HttpStatusCode getHttpStatus() {
        return httpStatus;
    }

    /**
     * 토스페이먼츠 에러 코드를 반환합니다.
     *
     * @return 에러 코드 문자열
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
     * HTTP 상태 코드가 4xx 클라이언트 오류 범주인지 판별합니다.
     *
     * @return 4xx 상태이면 {@code true}
     */
    public boolean is4xxClientError() {
        return httpStatus.is4xxClientError();
    }

    /**
     * HTTP 상태 코드가 5xx 서버 오류 범주인지 판별합니다.
     *
     * @return 5xx 상태이면 {@code true}
     */
    public boolean is5xxServerError() {
        return httpStatus.is5xxServerError();
    }

    /**
     * 예외의 에러 코드가 지정한 {@link TossPaymentsErrorCode}와 일치하는지 비교합니다.
     *
     * @param code 비교할 {@link TossPaymentsErrorCode}
     * @return 일치하면 {@code true}
     */
    public boolean matches(TossPaymentsErrorCode code) {
        return code != null && code.name().equals(errorCode);
    }
}
