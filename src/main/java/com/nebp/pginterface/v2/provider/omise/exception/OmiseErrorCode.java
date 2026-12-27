package com.nebp.pginterface.v2.provider.omise.exception;

/**
 * 오미세(Omise) 오류 응답 객체({@code "object": "error"})의 {@code code} 및 결제 실패
 * {@code failure_code}에 사용되는 주요 공식 에러 식별자 상수를 정의한 열거형입니다.
 */
public enum OmiseErrorCode {

    /** 잘못된 API 키 또는 Public/Secret 키 오용 ({@code 401}) */
    AUTHENTICATION_FAILURE("authentication_failure"),

    /** 만료·폐기된 API 키 사용 ({@code 403}) */
    KEY_EXPIRED_ERROR("key_expired_error"),

    /** 잘못된 요청 형식 또는 필수 파라미터 누락 ({@code 400}) */
    BAD_REQUEST("bad_request"),

    /** 대상 Charge·Customer·Card·Refund 리소스를 찾을 수 없음 ({@code 404}) */
    NOT_FOUND("not_found"),

    /** 잘못되었거나 이미 사용된 일회용 카드 토큰 */
    INVALID_CARD_TOKEN("invalid_card_token"),

    /** 유효하지 않은 카드 정보 */
    INVALID_CARD("invalid_card"),

    /** 잘못된 결제(Charge) 요청 파라미터 또는 상태 */
    INVALID_CHARGE("invalid_charge"),

    /** 승인 유효기간이 만료된 거래에 대한 매입·역거래 요청 */
    EXPIRED_CHARGE("expired_charge"),

    /** 미승인 또는 이미 매입된 거래에 대한 수동 매입 실패 */
    FAILED_CAPTURE("failed_capture"),

    /** 이미 매입되었거나 취소 불가능한 거래에 대한 승인 역거래(Reverse) 실패 */
    FAILED_REVERSE("failed_reverse"),

    /** 환불 가능 조건 미충족 또는 잔액 초과로 인한 환불 실패 */
    FAILED_REFUND("failed_refund"),

    /** 고객 또는 카드 리소스 삭제 실패 ({@code 422}) */
    FAILED_DELETION("failed_deletion"),

    /** 중복 {@code ref_id} 등 유효성 검증 실패 */
    USED_TOKEN("used_token"),

    /** 일반 결제 처리 거절 */
    FAILED_PROCESSING("failed_processing"),

    /** 사기 탐지(Fraud Check) 거절 */
    FAILED_FRAUD_CHECK("failed_fraud_check"),

    /** 한도 초과 또는 잔액 부족 */
    INSUFFICIENT_FUND("insufficient_fund"),

    /** 발급사 결제 거절 */
    PAYMENT_REJECTED("payment_rejected"),

    /** 유효기간 만료 카드 */
    EXPIRED_CARD("expired_card"),

    /** 분실·도난 신고 카드 */
    STOLEN_OR_LOST_CARD("stolen_or_lost_card"),

    /** 지정한 {@code Omise-Version}에서 지원하지 않는 직렬화 기능 */
    SERIALIZER_NOT_FOUND("serializer_not_found"),

    /** 지정한 {@code Omise-Version}에서 지원하지 않는 서비스 기능 */
    SERVICE_NOT_FOUND("service_not_found"),

    /** 요청 속도 제한 초과 ({@code 429}) */
    TOO_MANY_REQUESTS("too_many_requests"),

    /** 하위 결제망 통신 오류 */
    BACKEND_ERROR("backend_error"),

    /** 오미세 내부 서버 오류 ({@code 500}) */
    INTERNAL_ERROR("internal_error"),

    /** 일시적 서비스 불가 ({@code 503}) */
    SERVICE_NOT_AVAILABLE("service_not_available"),

    /** 매핑되지 않은 신규 또는 알 수 없는 에러 코드 */
    UNKNOWN("UNKNOWN");

    private final String code;

    /**
     * 오미세 원문 에러 코드 문자열로 상수를 초기화합니다.
     *
     * @param code 오미세 공식 에러 코드 문자열
     */
    OmiseErrorCode(String code) {
        this.code = code;
    }

    /**
     * 오미세 원문 에러 코드 문자열을 반환합니다.
     *
     * @return 원문 에러 코드 문자열
     */
    public String code() {
        return code;
    }

    /**
     * 문자열 에러 코드에 대응하는 {@link OmiseErrorCode} 상수를 조회합니다.
     *
     * @param rawCode 오미세 응답 에러 코드
     * @return 매칭되는 열거형 상수(없거나 {@code null}이면 {@link #UNKNOWN})
     */
    public static OmiseErrorCode fromCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            return UNKNOWN;
        }
        for (OmiseErrorCode candidate : values()) {
            if (candidate != UNKNOWN && candidate.code.equalsIgnoreCase(rawCode)) {
                return candidate;
            }
        }
        return UNKNOWN;
    }
}
