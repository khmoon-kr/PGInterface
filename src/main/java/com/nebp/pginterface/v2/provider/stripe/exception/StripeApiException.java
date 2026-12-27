package com.nebp.pginterface.v2.provider.stripe.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.provider.stripe.model.StripeErrorDetail;
import org.springframework.http.HttpStatusCode;

/**
 * 스트라이프(Stripe) API 호출 중 HTTP {@code 4xx} 또는 {@code 5xx} 오류 응답을 수신했을 때
 * 발생하는 예외입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속해 HTTP 상태 코드, {@code error.code}({@code errorCode}),
 * 마스킹된 {@code error.message}({@code errorMessage})를 보존하며, 스트라이프 고유 추적 헤더인
 * {@code Request-Id}({@link #getRequestId()}), 오류 유형({@link #getErrorType()}),
 * 카드 발급사 거절 사유({@link #getDeclineCode()}), 파라미터명({@link #getParam()}) 및
 * 구조화된 {@link StripeErrorDetail}을 함께 제공합니다.
 */
public class StripeApiException extends ExternalApiException {

    private final String requestId;
    private final StripeErrorDetail errorDetail;

    /**
     * HTTP 상태 코드와 스트라이프 에러 코드·메시지만으로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 스트라이프 {@code error.code}, {@code error.type} 또는 {@code HTTP_xxx}
     * @param errorMessage 마스킹된 오류 메시지
     */
    public StripeApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        this(httpStatus, errorCode, errorMessage, null, null);
    }

    /**
     * HTTP 상태 코드, 에러 코드·메시지, {@code Request-Id} 추적 헤더 및 {@link StripeErrorDetail}을 담아
     * 스트라이프 API 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 스트라이프 {@code error.code}, {@code error.type} 또는 {@code HTTP_xxx}
     * @param errorMessage 마스킹된 오류 메시지
     * @param requestId 응답 {@code Request-Id} 헤더 값(없으면 {@code null})
     * @param errorDetail 파싱된 {@link StripeErrorDetail} 상세(없으면 {@code null})
     */
    public StripeApiException(
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage,
            String requestId,
            StripeErrorDetail errorDetail
    ) {
        super(
                "Stripe API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
        this.requestId = requestId;
        this.errorDetail = errorDetail;
    }

    /**
     * 스트라이프 응답의 {@code Request-Id} 상관 추적 식별자(예: {@code req_...})를 반환합니다.
     *
     * @return 요청 추적 식별자(미포함 시 {@code null})
     */
    public String getRequestId() {
        return requestId;
    }

    /**
     * 파싱된 스트라이프 {@link StripeErrorDetail} 객체를 반환합니다.
     *
     * @return 오류 상세 객체(비정형 오류 본문이면 {@code null})
     */
    public StripeErrorDetail getErrorDetail() {
        return errorDetail;
    }

    /**
     * 스트라이프 오류 분류({@code card_error}, {@code invalid_request_error}, {@code idempotency_error} 등)를 반환합니다.
     *
     * @return 오류 분류 문자열(미포함 시 {@code null})
     */
    public String getErrorType() {
        return (errorDetail != null) ? errorDetail.type() : null;
    }

    /**
     * 카드 거절 시 발급사가 전달한 세부 거절 코드({@code decline_code}, 예: {@code insufficient_funds})를 반환합니다.
     *
     * @return 세부 거절 코드(미포함 시 {@code null})
     */
    public String getDeclineCode() {
        return (errorDetail != null) ? errorDetail.declineCode() : null;
    }

    /**
     * 오류를 유발한 요청 파라미터명({@code param})을 반환합니다.
     *
     * @return 오류 파라미터명(미포함 시 {@code null})
     */
    public String getParam() {
        return (errorDetail != null) ? errorDetail.param() : null;
    }

    /**
     * 스트라이프 공식 에러 코드 문서 URL({@code doc_url})을 반환합니다.
     *
     * @return 에러 문서 URL(미포함 시 {@code null})
     */
    public String getDocUrl() {
        return (errorDetail != null) ? errorDetail.docUrl() : null;
    }

    /**
     * 예외의 {@code errorCode}를 {@link StripeErrorCode} 상수로 변환해 반환합니다.
     *
     * @return 매핑된 {@link StripeErrorCode}(알 수 없는 코드면 {@link StripeErrorCode#UNKNOWN})
     */
    public StripeErrorCode resolveKnownErrorCode() {
        return StripeErrorCode.fromCode(getErrorCode());
    }

    /**
     * 예외의 {@code errorCode} 또는 {@code decline_code}가 지정한 {@link StripeErrorCode}와 일치하는지 비교합니다.
     *
     * @param expected 비교할 {@link StripeErrorCode}
     * @return {@code errorCode} 또는 {@code declineCode}가 일치하면 {@code true}
     */
    public boolean matches(StripeErrorCode expected) {
        if (expected == null) {
            return false;
        }
        String code = expected.code();
        return code.equalsIgnoreCase(getErrorCode()) || code.equalsIgnoreCase(getDeclineCode());
    }
}
