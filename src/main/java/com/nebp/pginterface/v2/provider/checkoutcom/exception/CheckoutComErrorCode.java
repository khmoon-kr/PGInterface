package com.nebp.pginterface.v2.provider.checkoutcom.exception;

/**
 * 체크아웃닷컴(Checkout.com) HTTP 오류 응답의 {@code error_type} 및 세부 {@code error_codes}
 * 배열에 포함되는 주요 에러 식별자 상수를 정의한 열거형입니다.
 *
 * <p>상위 애플리케이션은 {@link CheckoutComApiException#matches(CheckoutComErrorCode)}를 통해
 * 상위 오류 유형({@code request_invalid}, {@code processing_error} 등)과 세부 검증 오류 코드
 * ({@code payment_source_required}, {@code void_not_allowed} 등)를 일관되게 분기할 수 있습니다.
 */
public enum CheckoutComErrorCode {

    /** 요청 본문 또는 파라미터 유효성 검증 실패 ({@code 422}) */
    REQUEST_INVALID("request_invalid"),

    /** 처리 불가능한 엔티티 상태 또는 비즈니스 규칙 위반 ({@code 422}) */
    UNPROCESSABLE_ENTITY("unprocessable_entity"),

    /** 결제·환불 처리 중 매입사 또는 게이트웨이 거절 ({@code 422} / {@code 502}) */
    PROCESSING_ERROR("processing_error"),

    /** 유효하지 않거나 만료된 시크릿 키·OAuth 토큰 ({@code 401}) */
    UNAUTHORIZED("unauthorized"),

    /** 현재 거래 상태 또는 키 스코프에서 허용되지 않은 작업 ({@code 403}) */
    NOT_ALLOWED("not_allowed"),

    /** 대상 결제 또는 세션 리소스를 찾을 수 없음 ({@code 404}) */
    NOT_FOUND("not_found"),

    /** 동일 {@code Cko-Idempotency-Key}로 동시 요청이 진행 중임 ({@code 409}) */
    CONFLICT("conflict"),

    /** API 호출 속도 제한 초과 ({@code 429}) */
    TOO_MANY_REQUESTS("too_many_requests"),

    /** 결제 수단({@code source}) 필드 누락 */
    PAYMENT_SOURCE_REQUIRED("payment_source_required"),

    /** 지원하지 않거나 잘못된 통화 코드 */
    CURRENCY_INVALID("currency_invalid"),

    /** 유효하지 않은 결제·매입·환불 금액 */
    AMOUNT_INVALID("amount_invalid"),

    /** 유효기간이 만료된 카드 */
    CARD_EXPIRED("card_expired"),

    /** 잘못된 CVV 보안 코드 */
    CVV_INVALID("cvv_invalid"),

    /** 일회용 토큰({@code tok_...}) 만료 */
    TOKEN_EXPIRED("token_expired"),

    /** 이미 사용된 일회용 토큰 */
    TOKEN_IN_USE("token_in_use"),

    /** 매입 요청 금액이 승인 잔액을 초과함 */
    CAPTURE_VALUE_GREATER_THAN_AUTHORIZED("capture_value_greater_than_authorized"),

    /** 이미 매입 완료되었거나 취소 불가능한 거래에 대한 Void 요청 */
    VOID_NOT_ALLOWED("void_not_allowed"),

    /** 카드 브랜드 환불 승인 거절 */
    REFUND_AUTHORIZATION_DECLINED("refund_authorization_declined"),

    /** 환불 또는 부분 취소 요청 금액이 가능 잔액을 초과함 */
    AMOUNT_EXCEEDS_BALANCE("amount_exceeds_balance"),

    /** 매핑되지 않은 신규 또는 알 수 없는 에러 코드 */
    UNKNOWN("UNKNOWN");

    private final String code;

    /**
     * 체크아웃닷컴 원문 에러 코드 문자열로 상수를 초기화합니다.
     *
     * @param code 체크아웃닷컴 공식 에러 코드 문자열
     */
    CheckoutComErrorCode(String code) {
        this.code = code;
    }

    /**
     * 체크아웃닷컴 원문 에러 코드 문자열을 반환합니다.
     *
     * @return 원문 에러 코드 문자열
     */
    public String code() {
        return code;
    }

    /**
     * 응답 에러 코드 문자열에 대응하는 {@link CheckoutComErrorCode} 상수를 조회합니다.
     *
     * @param rawCode 체크아웃닷컴 응답의 {@code error_type} 또는 {@code error_codes} 원소
     * @return 매칭되는 열거형 상수(없거나 {@code null}이면 {@link #UNKNOWN})
     */
    public static CheckoutComErrorCode fromCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            return UNKNOWN;
        }
        for (CheckoutComErrorCode candidate : values()) {
            if (candidate != UNKNOWN && candidate.code.equalsIgnoreCase(rawCode)) {
                return candidate;
            }
        }
        return UNKNOWN;
    }
}
