package com.nebp.pginterface.v2.core.domain;

/**
 * 저장된 결제수단(빌링키)의 사용 가능 여부를 나타내는 상태 열거형입니다.
 */
public enum SavedPaymentMethodStatus {
    /** 자동결제 승인 요청에 사용할 수 있는 활성 상태 */
    ACTIVE,
    /** 만료, 삭제 또는 오류로 비활성화되어 결제를 시도할 수 없는 상태 */
    INACTIVE
}
