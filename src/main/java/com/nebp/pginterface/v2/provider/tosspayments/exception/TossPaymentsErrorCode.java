package com.nebp.pginterface.v2.provider.tosspayments.exception;

import java.util.Arrays;
import java.util.Optional;

/**
 * 토스페이먼츠 API 연동에서 분기 처리(멱등 조회, 수단 비활성화, 재시도 평가 등)가 필요한
 * 주요 에러 코드를 정의하는 열거형입니다.
 */
public enum TossPaymentsErrorCode {
    /** 이미 동일 주문 또는 결제 키로 처리된 결제 요청 */
    ALREADY_PROCESSED_PAYMENT,
    /** 결제수단 제공사(카드사·은행·간편결제사) 측 일시적 오류 */
    PROVIDER_ERROR,
    /** 토스페이먼츠 내부 시스템 처리 실패 */
    FAILED_INTERNAL_SYSTEM_PROCESSING,
    /** 만료되었거나 존재하지 않는 결제 세션 */
    NOT_FOUND_PAYMENT_SESSION,
    /** 유효하지 않은 빌링키 */
    INVALID_BILLING_KEY,
    /** 이미 삭제되어 사용할 수 없는 빌링키 */
    DELETED_BILLING_KEY,
    /** 취소 가능 금액을 초과했거나 취소 불가 금액인 경우 */
    NOT_CANCELABLE_AMOUNT,
    /** 결제 상태 상 API 취소가 불가능한 거래 */
    NOT_CANCELABLE_PAYMENT;

    /**
     * 원시 에러 코드 문자열에 해당하는 {@link TossPaymentsErrorCode} 열거 상수를 조회합니다.
     *
     * @param code 토스페이먼츠 에러 코드 문자열
     * @return 매칭되는 {@link TossPaymentsErrorCode}의 {@link Optional}, 미정의 코드이면 빈 {@link Optional}
     */
    public static Optional<TossPaymentsErrorCode> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(value -> value.name().equals(code))
                .findFirst();
    }
}
