package com.nebp.pginterface.v2.provider.worldpayaccess.exception;

import java.util.Arrays;
import java.util.Optional;

/**
 * 월드페이 엑세스(Worldpay Access) API 오류 응답 본문의 {@code errorName} 필드로 반환되는
 * 주요 표준 에러 식별자를 정의하는 열거형입니다.
 */
public enum WorldpayAccessErrorCode {
    /** 필수 HTTP 헤더(예: {@code WP-Api-Version}) 누락 */
    HEADER_IS_MISSING("headerIsMissing"),
    /** HTTP 헤더 값이 허용 형식과 일치하지 않음 */
    HEADER_HAS_INVALID_VALUE("headerHasInvalidValue"),
    /** 필수 요청 본문이 비어 있음 */
    BODY_IS_EMPTY("bodyIsEmpty"),
    /** 요청 본문이 유효한 JSON 형식이 아님 */
    BODY_IS_NOT_JSON("bodyIsNotJson"),
    /** 요청 JSON 본문이 API 스키마 검증에 실패함 */
    BODY_DOES_NOT_MATCH_SCHEMA("bodyDoesNotMatchSchema"),
    /** 요청 URL 경로 또는 파라미터에 유효하지 않은 값 포함 */
    URL_CONTAINS_INVALID_VALUE("urlContainsInvalidValue"),
    /** 유효하지 않은 Basic 인증 자격 증명 또는 권한 부족(HTTP 401/403) */
    NOT_AUTHORIZED("notAuthorized"),
    /** 요청한 결제 리소스 또는 액션 링크를 찾을 수 없음(HTTP 404) */
    RESOURCE_NOT_FOUND("resourceNotFound"),
    /** 지원하지 않는 {@code Accept} 헤더(HTTP 406) */
    NOT_ACCEPTABLE("notAcceptable"),
    /** 지원하지 않는 {@code Content-Type} 미디어 타입(HTTP 415) */
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType"),
    /** 요청한 {@code merchant.entity}가 설정되지 않음 */
    ENTITY_IS_NOT_CONFIGURED("entityIsNotConfigured"),
    /** 가맹점 계정이 해당 기능에 대해 구성되지 않음 */
    MERCHANT_IS_NOT_CONFIGURED("merchantIsNotConfigured"),
    /** 해당 엔티티에서 지원하지 않는 통화 코드 */
    CURRENCY_IS_NOT_SUPPORTED("currencyIsNotSupported"),
    /** 지원하지 않는 결제수단 또는 카드 브랜드 */
    PAYMENT_INSTRUMENT_IS_NOT_SUPPORTED("paymentInstrumentIsNotSupported"),
    /** 저장된 토큰의 기반 카드 유효기간 만료 */
    UNDERLYING_PAYMENT_INSTRUMENT_HAS_EXPIRED("underlyingPaymentInstrumentHasExpired"),
    /** 현재 결제 상태에서 수행할 수 없는 후속 액션 호출 */
    ACTION_IS_NOT_AVAILABLE("actionIsNotAvailable"),
    /** 월드페이 내부 서버 처리 오류(HTTP 500) */
    INTERNAL_ERROR_OCCURRED("internalErrorOccurred"),
    /** 월드페이 서비스 일시 장애(HTTP 503) */
    SERVICE_UNAVAILABLE("serviceUnavailable");

    private final String code;

    /**
     * 공식 월드페이 {@code errorName} 문자열을 매핑해 열거 상수를 초기화합니다.
     *
     * @param code 월드페이 {@code errorName} 원문 코드
     */
    WorldpayAccessErrorCode(String code) {
        this.code = code;
    }

    /**
     * 월드페이 응답 JSON의 {@code errorName} 원문 문자열을 반환합니다.
     *
     * @return 월드페이 {@code errorName} 코드
     */
    public String code() {
        return code;
    }

    /**
     * 원시 {@code errorName} 문자열에 대응하는 {@link WorldpayAccessErrorCode}를 조회합니다.
     *
     * @param errorName 월드페이 오류 응답의 {@code errorName} 문자열
     * @return 매칭되는 {@link WorldpayAccessErrorCode}의 {@link Optional}, 미정의 코드이면 빈 {@link Optional}
     */
    public static Optional<WorldpayAccessErrorCode> fromCode(String errorName) {
        if (errorName == null || errorName.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(value -> value.code.equals(errorName))
                .findFirst();
    }
}
