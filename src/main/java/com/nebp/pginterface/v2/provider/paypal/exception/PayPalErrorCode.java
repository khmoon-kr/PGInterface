package com.nebp.pginterface.v2.provider.paypal.exception;

import java.util.Locale;

/**
 * 페이팔(PayPal) OAuth2, Orders v2, Payments v2 및 Vault v3 API에서 반환되는 주요 오류 이름({@code name}),
 * 세부 이슈 코드({@code details[].issue}) 및 OAuth 오류({@code error})를 정의하는 열거형입니다.
 *
 * <p>페이팔은 대부분의 결제 거절을 HTTP {@code 422 UNPROCESSABLE_ENTITY}로 반환하고 실제 원인을
 * {@code details[0].issue}(예: {@link #INSTRUMENT_DECLINED}, {@link #ORDER_ALREADY_CAPTURED})에 담으므로,
 * 상위 애플리케이션은 {@link PayPalApiException#matches(PayPalErrorCode)}로 정밀하게 분기할 수 있습니다.
 */
public enum PayPalErrorCode {

    /** 구매자 결제수단 한도 초과·발급사 거절(결제수단 재선택 유도 대상) */
    INSTRUMENT_DECLINED("INSTRUMENT_DECLINED"),

    /** 3DS 등 추가 구매자 인증 액션 필요 */
    PAYER_ACTION_REQUIRED("PAYER_ACTION_REQUIRED"),

    /** 이미 매입(Capture) 완료된 주문에 대한 중복 매입 요청(단건 조회로 멱등 복구 대상) */
    ORDER_ALREADY_CAPTURED("ORDER_ALREADY_CAPTURED"),

    /** 이미 승인(Authorize) 완료된 주문에 대한 중복 승인 요청 */
    ORDER_ALREADY_AUTHORIZED("ORDER_ALREADY_AUTHORIZED"),

    /** 구매자 승인 전 상태에서 매입·승인 시도 */
    ORDER_NOT_APPROVED("ORDER_NOT_APPROVED"),

    /** 중복 가맹점 송장 번호(invoice_id) 거절 */
    DUPLICATE_INVOICE_ID("DUPLICATE_INVOICE_ID"),

    /** 카드 유효기간 만료 */
    CARD_EXPIRED("CARD_EXPIRED"),

    /** 카드 또는 거래 규정 위반 거절 */
    COMPLIANCE_VIOLATION("COMPLIANCE_VIOLATION"),

    /** 이미 전액 환불된 매입 건에 대한 추가 환불 요청 */
    CAPTURE_FULLY_REFUNDED("CAPTURE_FULLY_REFUNDED"),

    /** 이미 매입된 승인(Authorization) 건 */
    AUTHORIZATION_ALREADY_CAPTURED("AUTHORIZATION_ALREADY_CAPTURED"),

    /** 이미 취소(Void)된 승인 건 */
    AUTHORIZATION_VOIDED("AUTHORIZATION_VOIDED"),

    /** 승인 유효기간 만료 */
    AUTHORIZATION_EXPIRED("AUTHORIZATION_EXPIRED"),

    /** 존재하지 않거나 해지된 Vault 결제수단 토큰(결제수단 비활성화 대상) */
    VAULT_TOKEN_NOT_FOUND("VAULT_TOKEN_NOT_FOUND"),

    /** 만료되거나 유효하지 않은 Vault Setup Token */
    SETUP_TOKEN_EXPIRED("SETUP_TOKEN_EXPIRED"),

    /** 지정한 리소스(주문·매입·환불·토큰) 미존재 (HTTP 404) */
    RESOURCE_NOT_FOUND("RESOURCE_NOT_FOUND"),

    /** 동일 리소스 동시 처리 충돌 (HTTP 409) */
    RESOURCE_CONFLICT("RESOURCE_CONFLICT"),

    /** 요청 스키마 또는 파라미터 형식 오류 (HTTP 400) */
    INVALID_REQUEST("INVALID_REQUEST"),

    /** 비즈니스 검증 실패 상위 분류 (HTTP 422) */
    UNPROCESSABLE_ENTITY("UNPROCESSABLE_ENTITY"),

    /** 권한 부족 또는 Vault 기능 미활성화 (HTTP 403) */
    PERMISSION_DENIED("PERMISSION_DENIED"),

    /** OAuth2 Client ID / Client Secret 인증 실패 (HTTP 401) */
    INVALID_CLIENT("invalid_client"),

    /** 액세스 토큰 만료 또는 유효하지 않음 (HTTP 401) */
    INVALID_TOKEN("invalid_token"),

    /** 호출 빈도 제한 초과 (HTTP 429) */
    RATE_LIMIT_REACHED("RATE_LIMIT_REACHED"),

    /** 페이팔 내부 서버 오류 (HTTP 500 — 미확정 대사 대상) */
    INTERNAL_SERVER_ERROR("INTERNAL_SERVER_ERROR"),

    /** 페이팔 서비스 일시 불가 (HTTP 503 — 미확정 대사 대상) */
    SERVICE_UNAVAILABLE("SERVICE_UNAVAILABLE"),

    /** 사전에 정의되지 않은 신규·기타 페이팔 오류 코드 */
    UNKNOWN("UNKNOWN");

    private final String code;

    /**
     * 원시 페이팔 오류·이슈 코드 문자열을 바인딩합니다.
     *
     * @param code 페이팔 공식 오류 코드 문자열
     */
    PayPalErrorCode(String code) {
        this.code = code;
    }

    /**
     * 페이팔 원시 오류·이슈 코드 문자열을 반환합니다.
     *
     * @return 원시 오류 코드 문자열
     */
    public String code() {
        return code;
    }

    /**
     * 원시 문자열로부터 일치하는 {@link PayPalErrorCode}를 대소문자 무관하게 조회합니다.
     *
     * @param rawCode 페이팔 응답의 이슈 또는 오류 코드 문자열
     * @return 매핑된 {@link PayPalErrorCode}(일치 항목이 없으면 {@link #UNKNOWN})
     */
    public static PayPalErrorCode fromCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            return UNKNOWN;
        }
        String normalized = rawCode.trim().toLowerCase(Locale.ROOT);
        for (PayPalErrorCode candidate : values()) {
            if (candidate != UNKNOWN && candidate.code.toLowerCase(Locale.ROOT).equals(normalized)) {
                return candidate;
            }
        }
        return UNKNOWN;
    }
}
