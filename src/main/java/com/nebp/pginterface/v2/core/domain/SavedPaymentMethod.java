package com.nebp.pginterface.v2.core.domain;

import java.time.OffsetDateTime;

/**
 * 암호화된 빌링키와 함께 저장되는 고객 결제수단 도메인 모델 레코드입니다.
 *
 * <p>보안 원칙에 따라 평문 빌링키는 보관하지 않고 암호문({@code encryptedBillingKey})만 저장하며,
 * {@link #toString()} 호출 시 암호문 필드는 {@code [MASKED]}로 출력됩니다.
 *
 * @param id 내부 저장 결제수단 식별자
 * @param customerKey 가맹점 고객 식별자
 * @param methodType PG 독립 결제수단 유형({@link PaymentMethodType})
 * @param encryptedBillingKey AES-GCM 등으로 암호화된 빌링키 문자열
 * @param bankCode 카드사·은행·간편결제 기관 코드
 * @param status 결제수단 활성/비활성 상태
 * @param authenticatedAt 빌링키 발급 인증 시각
 */
public record SavedPaymentMethod(
        String id,
        String customerKey,
        PaymentMethodType methodType,
        String encryptedBillingKey,
        String bankCode,
        SavedPaymentMethodStatus status,
        OffsetDateTime authenticatedAt
) {

    /**
     * 기존 속성은 유지한 채 상태({@code status})만 변경한 새 {@link SavedPaymentMethod} 인스턴스를 반환합니다.
     *
     * @param newStatus 적용할 신규 결제수단 상태
     * @return 상태가 변경된 불변 {@link SavedPaymentMethod} 복사본
     */
    public SavedPaymentMethod withStatus(SavedPaymentMethodStatus newStatus) {
        return new SavedPaymentMethod(
                id,
                customerKey,
                methodType,
                encryptedBillingKey,
                bankCode,
                newStatus,
                authenticatedAt
        );
    }

    /**
     * 암호화된 빌링키가 로그 등에 노출되지 않도록 마스킹한 문자열 표현을 반환합니다.
     *
     * @return {@code encryptedBillingKey}가 {@code [MASKED]} 처리된 문자열
     */
    @Override
    public String toString() {
        return "SavedPaymentMethod["
                + "id=" + id
                + ", customerKey=" + customerKey
                + ", methodType=" + methodType
                + ", encryptedBillingKey=[MASKED]"
                + ", bankCode=" + bankCode
                + ", status=" + status
                + ", authenticatedAt=" + authenticatedAt
                + ']';
    }
}
