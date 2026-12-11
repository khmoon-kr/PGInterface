package com.nebp.pginterface.v2.core.domain;

/**
 * EBP 서비스에서 지원하는 결제수단 유형을 정의하는 열거형입니다.
 */
public enum EbpPaymentMethodType {
    /** 토스페이 간편결제 수단 */
    TOSSPAY,
    /** 등록 계좌 기반 빠른계좌이체(빌링키) 수단 */
    QUICK_TRANSFER
}
