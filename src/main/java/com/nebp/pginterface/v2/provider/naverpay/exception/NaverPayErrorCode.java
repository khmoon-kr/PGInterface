package com.nebp.pginterface.v2.provider.naverpay.exception;

/**
 * 네이버페이(Naver Pay) 단건결제 및 자동·정기결제 API가 반환하는 공식 결과 코드({@code code})를
 * 유형화한 열거형입니다.
 *
 * <p>상위 애플리케이션은 {@link NaverPayApiException#matches(NaverPayErrorCode)} 또는
 * {@link NaverPayApiException#resolveKnownErrorCode()}를 사용해 중복 처리 조회 복구,
 * 은행·원천사 점검 재시도, 만료된 자동결제 등록번호 비활성화 또는 거절 안내 분기를 수행할 수 있습니다.
 */
public enum NaverPayErrorCode {

    /** 일반 결제·취소 실패 (상세 사유는 {@code message} 및 {@code error.type} 참조) */
    FAIL("Fail"),

    /** 필수 요청 파라미터 누락 */
    REQUIRE_PARAMETER("RequireParameter"),

    /** 요청 파라미터 값이 유효 조건을 만족하지 않음 */
    INVALID_PARAMETER("InvalidParameter"),

    /** 조회·요청 조건이 규격을 만족하지 않음 */
    REQUIRE_CONDITION("RequireCondition"),

    /** 조회 검색 기간 오류 (31일 초과 등) */
    TIME_CONDITION_ERROR("TimeConditionError"),

    /** 유효하지 않은 가맹점 인증·상태 */
    INVALID_MERCHANT("InvalidMerchant"),

    /** 해당 API를 지원하지 않는 정산 유형의 가맹점 */
    NOT_SUPPORTED_MERCHANT("NotSupportedMerchant"),

    /** 유효하지 않은 네이버페이 결제번호({@code paymentId}) */
    INVALID_PAYMENT_ID("InvalidPaymentId"),

    /** 유효하지 않은 자동결제 등록번호({@code recurrentId}) */
    INVALID_RECURRENT_ID("InvalidRecurrentId"),

    /** 이미 해지된 자동결제 등록번호 */
    EXPIRED("Expired"),

    /** 결제창(30분) 또는 결제 승인(10분) 가능 시간 초과 */
    TIME_EXPIRED("TimeExpired"),

    /** 동일 결제번호로 요청이 이미 진행 중 */
    ALREADY_ON_GOING("AlreadyOnGoing"),

    /** 동일 결제번호로 이미 결제 승인이 완료됨 */
    ALREADY_COMPLETE("AlreadyComplete"),

    /** 이미 전액 취소 완료된 결제 */
    ALREADY_CANCELED("AlreadyCanceled"),

    /** 이미 거래 완료(구매확정) 처리된 결제 */
    ALREADY_CONFIRM("AlreadyConfirm"),

    /** 취소 요청 금액이 잔여 취소 가능 금액을 초과 */
    OVER_REMAIN_AMOUNT("OverRemainAmount"),

    /** 직전 취소 요청이 미완료 상태여서 선행 재시도가 필요함 */
    PRE_CANCEL_NOT_COMPLETE("PreCancelNotComplete"),

    /** 취소 가능 기한(+1095일) 만료 */
    CANCEL_DEADLINE_EXPIRED("CancelDeadlineExpired"),

    /** 원천사 사유로 취소가 즉시 완료되지 않았으나 네이버페이가 자동 재처리 예정인 상태 */
    CANCEL_NOT_COMPLETE("CancelNotComplete"),

    /** 취소 가능한 과면세 잔액보다 큰 금액 요청 */
    TAX_SCOPE_AMT_GREATER_THAN_REMAIN_ERROR("TaxScopeAmtGreaterThanRemainError"),

    /** 과세 + 면세 + 컵 보증금 합계가 취소 요청 금액과 불일치 */
    TAX_SCOPE_AMOUNT_ERROR("TaxScopeAmountError"),

    /** 가맹점 기대 잔액({@code expectedRestAmount})과 네이버페이 잔액 불일치 */
    REST_AMOUNT_DIFF("RestAmountDiff"),

    /** 즉시 할인 정책 조건에 위배되어 부분 취소 불가 */
    INVALID_DISCOUNT_CANCEL_CONDITION("InvalidDiscountCancelCondition"),

    /** 본인 카드 인증 오류 */
    OWNER_AUTH_FAIL("OwnerAuthFail"),

    /** 은행 공통망 정기 점검 시간(23:45 ~ 00:10 등) */
    BANK_CHECK_TIME("BankCheckTime"),

    /** 충전 계좌 점검 중 */
    BANK_MAINTENANCE("BankMaintenance"),

    /** 충전 연결 계좌 잔액 부족 */
    NOT_ENOUGH_ACCOUNT_BALANCE("NotEnoughAccountBalance"),

    /** 미성년자 일·월 결제 한도 초과 */
    UNDER_AGE_AMOUNT_LIMIT("UnderAgeAmountLimit"),

    /** 미성년자 한도 검증 실패 */
    FAIL_UNDER_AGE_AMOUNT_LIMIT_VALIDATION("FailUnderAgeAmountLimitValidation"),

    /** 사용자 결제 차단 설정에 따른 결제 불가 */
    PAYMENT_BLOCKED("PaymentBlocked"),

    /** 네이버페이 서비스 점검 중 */
    MAINTENANCE_ONGOING("MaintenanceOngoing"),

    /** 원천사(카드사·은행) 장애 또는 긴급 점검 진행 중 */
    FAULT_CHECK_ONGOING("FaultCheckOngoing"),

    /** 사전에 정의되지 않은 신규 또는 비표준 결과 코드 */
    UNKNOWN("UNKNOWN");

    private final String code;

    /**
     * 네이버페이 원문 결과 코드 문자열을 바인딩합니다.
     *
     * @param code 네이버페이 결과 코드 문자열
     */
    NaverPayErrorCode(String code) {
        this.code = code;
    }

    /**
     * 네이버페이 원문 결과 코드 문자열을 반환합니다.
     *
     * @return 원문 결과 코드
     */
    public String code() {
        return code;
    }

    /**
     * 원문 결과 코드 문자열에 매핑되는 {@link NaverPayErrorCode}를 대소문자 구분 없이 조회합니다.
     *
     * @param rawCode 네이버페이 응답 {@code code} 값
     * @return 일치하는 상수(없거나 {@code null}이면 {@link #UNKNOWN})
     */
    public static NaverPayErrorCode fromCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            return UNKNOWN;
        }
        for (NaverPayErrorCode candidate : values()) {
            if (candidate != UNKNOWN && candidate.code.equalsIgnoreCase(rawCode.trim())) {
                return candidate;
            }
        }
        return UNKNOWN;
    }
}
