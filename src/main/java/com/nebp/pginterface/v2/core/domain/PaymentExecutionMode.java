package com.nebp.pginterface.v2.core.domain;

/**
 * 결제 어댑터가 수행할 결제 플로우 실행 모드를 정의하는 열거형입니다.
 */
public enum PaymentExecutionMode {
    /** 결제창 인증 완료 후 즉시 결제를 승인하는 일반결제 모드 */
    PAY_NOW,
    /** 1회성 {@code authKey}로 빌링키를 발급받아 결제수단을 등록(선택적으로 즉시결제 포함)하는 모드 */
    REGISTER_METHOD,
    /** 이미 저장된 결제수단(빌링키)을 이용해 자동 결제를 승인하는 모드 */
    CHARGE_SAVED
}
