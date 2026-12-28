package com.nebp.pginterface.v2.provider.naverpay.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import org.springframework.http.HttpStatusCode;

/**
 * 네이버페이(Naver Pay) API 호출 중 HTTP {@code 4xx}/{@code 5xx} 오류 응답을 수신했거나,
 * HTTP {@code 200 OK} 본문 내부의 결과 코드({@code code})가 실패 코드로 반환되었을 때 발생하는 예외입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속하며, 네이버페이 세부 오류 분류({@code error.type}),
 * 응답 {@code X-NaverPay-Idempotency-Key} 헤더 및 HTTP 200 본문 내 비즈니스 거절 여부
 * ({@link #isBusinessReplyError()})를 함께 보존합니다.
 */
public class NaverPayApiException extends ExternalApiException {

    private final String errorType;
    private final String idempotencyKey;
    private final boolean businessReplyError;

    /**
     * HTTP 상태 코드와 네이버페이 에러 코드·메시지만으로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 네이버페이 응답 {@code code} 또는 {@code HTTP_xxx}
     * @param errorMessage 마스킹된 상세 오류 메시지
     */
    public NaverPayApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        this(httpStatus, errorCode, errorMessage, null, null, false);
    }

    /**
     * HTTP 상태 코드, 에러 코드·메시지, 세부 오류 타입, 멱등성 키 헤더 및 HTTP 200 본문 거절 여부를 담아
     * 네이버페이 API 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 네이버페이 응답 {@code code} 또는 {@code HTTP_xxx}
     * @param errorMessage 마스킹된 상세 오류 메시지
     * @param errorType 응답 {@code error.type} 값(없으면 {@code null})
     * @param idempotencyKey 응답 {@code X-NaverPay-Idempotency-Key} 헤더 값(없으면 {@code null})
     * @param businessReplyError HTTP {@code 200 OK} 본문 내 비정상 {@code code}로부터 변환된 예외인지 여부
     */
    public NaverPayApiException(
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage,
            String errorType,
            String idempotencyKey,
            boolean businessReplyError
    ) {
        super(
                "NaverPay API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
        this.errorType = errorType;
        this.idempotencyKey = idempotencyKey;
        this.businessReplyError = businessReplyError;
    }

    /**
     * 네이버페이 오류 본문의 {@code error.type}(예: {@code insufficient_funds})을 반환합니다.
     *
     * @return 세부 오류 타입(미포함 시 {@code null})
     */
    public String getErrorType() {
        return errorType;
    }

    /**
     * 네이버페이 응답에 에코된 {@code X-NaverPay-Idempotency-Key} 헤더 값을 반환합니다.
     *
     * @return 멱등성 키 헤더 값(미포함 시 {@code null})
     */
    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    /**
     * HTTP 상태 코드는 {@code 200 OK}였으나 응답 JSON의 {@code code}가 실패 코드여서 변환된 예외인지 반환합니다.
     *
     * @return HTTP 200 비즈니스 거절 응답이면 {@code true}
     */
    public boolean isBusinessReplyError() {
        return businessReplyError;
    }

    /**
     * 동일 {@code X-NaverPay-Idempotency-Key} 중복 요청으로 인해 HTTP {@code 409 Conflict}가 반환되었는지 확인합니다.
     *
     * @return HTTP 409 중복 멱등 요청이면 {@code true}
     */
    public boolean isIdempotentConflict() {
        return getHttpStatus().value() == 409;
    }

    /**
     * 예외의 {@code errorCode}를 {@link NaverPayErrorCode} 열거형 상수로 변환합니다.
     *
     * @return 매핑된 {@link NaverPayErrorCode}(알 수 없는 코드면 {@link NaverPayErrorCode#UNKNOWN})
     */
    public NaverPayErrorCode resolveKnownErrorCode() {
        return NaverPayErrorCode.fromCode(getErrorCode());
    }

    /**
     * 예외의 {@code errorCode}가 지정한 {@link NaverPayErrorCode}와 일치하는지 비교합니다.
     *
     * @param expected 비교할 {@link NaverPayErrorCode}
     * @return 대소문자 무관하게 일치하면 {@code true}
     */
    public boolean matches(NaverPayErrorCode expected) {
        return expected != null && expected.code().equalsIgnoreCase(getErrorCode());
    }
}
