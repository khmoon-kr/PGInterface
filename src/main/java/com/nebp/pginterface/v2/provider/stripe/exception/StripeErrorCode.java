package com.nebp.pginterface.v2.provider.stripe.exception;

import java.util.Locale;

/**
 * 상위 애플리케이션이 스트라이프(Stripe) HTTP 오류 응답을 비즈니스 예외 변환, 3DS 재인증 유도,
 * 저장 결제수단 비활성화 또는 대사(Reconciliation) 대상으로 분기할 때 참조하는 주요 에러 코드 열거형입니다.
 *
 * <ul>
 *   <li>{@link #CARD_DECLINED}, {@link #INSUFFICIENT_FUNDS}, {@link #EXPIRED_CARD},
 *       {@link #INCORRECT_CVC}, {@link #INCORRECT_NUMBER}: 카드 발급사 거절 또는 유효성 실패</li>
 *   <li>{@link #AUTHENTICATION_REQUIRED}, {@link #SETUP_INTENT_AUTHENTICATION_FAILURE}:
 *       MIT 오프세션 또는 수단 등록 중 고객 SCA/3DS 추가 인증 필요</li>
 *   <li>{@link #PAYMENT_INTENT_UNEXPECTED_STATE}, {@link #CHARGE_ALREADY_CAPTURED},
 *       {@link #CHARGE_ALREADY_REFUNDED}: 중복 요청 또는 상태 전이 불일치(원장 조회 대사 필요)</li>
 *   <li>{@link #IDEMPOTENCY_KEY_IN_USE}, {@link #RATE_LIMIT}: 동일 멱등키 동시 처리 중 또는 호출량 제한</li>
 * </ul>
 */
public enum StripeErrorCode {

    /** 카드 발급사 거절 ({@code card_declined}) */
    CARD_DECLINED("card_declined"),

    /** 잔액 또는 한도 부족 ({@code insufficient_funds}) */
    INSUFFICIENT_FUNDS("insufficient_funds"),

    /** 유효기간 만료 카드 ({@code expired_card}) */
    EXPIRED_CARD("expired_card"),

    /** CVC 보안 코드 불일치 ({@code incorrect_cvc}) */
    INCORRECT_CVC("incorrect_cvc"),

    /** 유효하지 않은 카드 번호 ({@code incorrect_number}) */
    INCORRECT_NUMBER("incorrect_number"),

    /** 카드 처리 중 일시적 오류 ({@code processing_error}) */
    PROCESSING_ERROR("processing_error"),

    /** 오프세션 과금 시 고객 3DS/SCA 인증 필요 ({@code authentication_required}) */
    AUTHENTICATION_REQUIRED("authentication_required"),

    /** PaymentIntent 확정 실패 ({@code payment_intent_authentication_failure}) */
    PAYMENT_INTENT_AUTHENTICATION_FAILURE("payment_intent_authentication_failure"),

    /** 호환되지 않는 결제수단 ({@code payment_intent_incompatible_payment_method}) */
    PAYMENT_INTENT_INCOMPATIBLE_PAYMENT_METHOD("payment_intent_incompatible_payment_method"),

    /** PaymentIntent 상태 전이 불가 ({@code payment_intent_unexpected_state}) */
    PAYMENT_INTENT_UNEXPECTED_STATE("payment_intent_unexpected_state"),

    /** SetupIntent 인증 실패 ({@code setup_intent_authentication_failure}) */
    SETUP_INTENT_AUTHENTICATION_FAILURE("setup_intent_authentication_failure"),

    /** 이미 매입 완료된 거래 ({@code charge_already_captured}) */
    CHARGE_ALREADY_CAPTURED("charge_already_captured"),

    /** 이미 전액 환불 완료된 거래 ({@code charge_already_refunded}) */
    CHARGE_ALREADY_REFUNDED("charge_already_refunded"),

    /** 허용 상한을 초과한 결제/환불 금액 ({@code amount_too_large}) */
    AMOUNT_TOO_LARGE("amount_too_large"),

    /** 필수 파라미터 누락 ({@code parameter_missing}) */
    PARAMETER_MISSING("parameter_missing"),

    /** 빈 파라미터 전달 ({@code parameter_invalid_empty}) */
    PARAMETER_INVALID_EMPTY("parameter_invalid_empty"),

    /** 알 수 없는 파라미터 전달 ({@code parameter_unknown}) */
    PARAMETER_UNKNOWN("parameter_unknown"),

    /** 대상 리소스 미존재 ({@code resource_missing}) */
    RESOURCE_MISSING("resource_missing"),

    /** 동일 멱등키 요청 동시 실행 또는 파라미터 불일치 ({@code idempotency_key_in_use}) */
    IDEMPOTENCY_KEY_IN_USE("idempotency_key_in_use"),

    /** API 호출 빈도 제한 초과 ({@code rate_limit}) */
    RATE_LIMIT("rate_limit"),

    /** 만료된 API 키 ({@code api_key_expired}) */
    API_KEY_EXPIRED("api_key_expired"),

    /** 열거형에 사전 등록되지 않은 신규·기타 스트라이프 에러 코드 */
    UNKNOWN("unknown");

    private final String code;

    /**
     * 스트라이프 공식 에러 코드 문자열을 바인딩하는 생성자입니다.
     *
     * @param code 스트라이프 소문자 에러 코드
     */
    StripeErrorCode(String code) {
        this.code = code;
    }

    /**
     * 스트라이프 공식 소문자 에러 코드 문자열을 반환합니다.
     *
     * @return 공식 에러 코드 문자열
     */
    public String code() {
        return code;
    }

    /**
     * 문자열 에러 코드에 대응하는 {@link StripeErrorCode} 상수를 조회합니다.
     *
     * @param rawCode 스트라이프 응답의 {@code error.code} 또는 {@code error.type} 문자열
     * @return 매핑된 {@link StripeErrorCode}(일치 항목이 없으면 {@link #UNKNOWN})
     */
    public static StripeErrorCode fromCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            return UNKNOWN;
        }
        String normalized = rawCode.trim().toLowerCase(Locale.ROOT);
        for (StripeErrorCode candidate : values()) {
            if (candidate != UNKNOWN && candidate.code.equals(normalized)) {
                return candidate;
            }
        }
        return UNKNOWN;
    }
}
