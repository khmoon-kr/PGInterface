package com.nebp.pginterface.v2.provider.tosspayments.domain;

import com.nebp.pginterface.v2.core.domain.PaymentMethodType;

/**
 * 토스페이먼츠(TossPayments) v2 연동에서 지원하는 결제수단 유형을 정의하는 열거형입니다.
 */
public enum TossPaymentsMethodType implements PaymentMethodType {
    /** 토스페이(TossPay) 간편결제 수단(단건 일반결제 전용) */
    TOSSPAY(false),
    /** 등록 계좌 기반 빠른계좌이체 수단(단건 일반결제 및 빌링키 자동결제 지원) */
    QUICK_TRANSFER(true);

    private final boolean billingSupported;

    /**
     * 빌링키 발급·자동결제 지원 여부와 함께 토스페이먼츠 결제수단 상수를 초기화합니다.
     *
     * @param billingSupported 빌링키 등록 및 저장 수단 자동결제 지원 여부
     */
    TossPaymentsMethodType(boolean billingSupported) {
        this.billingSupported = billingSupported;
    }

    /**
     * 열거 상수 이름 기반의 결제수단 식별 코드를 반환합니다.
     *
     * @return 결제수단 코드 문자열
     */
    @Override
    public String code() {
        return name();
    }

    /**
     * 해당 결제수단이 빌링키 발급({@code REGISTER_METHOD}) 및 저장 수단 과금({@code CHARGE_SAVED})을
     * 지원하는지 반환합니다.
     *
     * @return 빌링 자동결제를 지원하면 {@code true}
     */
    public boolean supportsBilling() {
        return billingSupported;
    }
}
