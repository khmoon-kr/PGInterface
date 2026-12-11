package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.SavedPaymentMethod;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodPort;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodStatus;
import com.nebp.pginterface.v2.core.exception.PaymentErrorAction;
import com.nebp.pginterface.v2.core.exception.PgBusinessException;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import com.nebp.pginterface.v2.provider.tosspayments.domain.TossPaymentsMethodType;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingIssueResponse;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/**
 * 토스페이먼츠 빌링키의 암호화 저장과 기저장 결제수단 조회·상태 검증·소유권 확인·복호화를
 * 전담하는 단일 책임 협력 클래스입니다.
 */
final class TossPaymentsBillingKeyManager {

    private final BillingKeyCrypto billingKeyCrypto;
    private final SavedPaymentMethodPort savedPaymentMethodPort;
    private final TossPaymentsValidator validator;

    /**
     * 빌링키 암호화 포트, 저장 결제수단 영속화 포트 및 검증기를 주입받아 관리자를 초기화합니다.
     *
     * @param billingKeyCrypto 빌링키 암복호화 포트
     * @param savedPaymentMethodPort 저장 결제수단 영속화 포트
     * @param validator 결제수단·입력 검증기
     */
    TossPaymentsBillingKeyManager(
            BillingKeyCrypto billingKeyCrypto,
            SavedPaymentMethodPort savedPaymentMethodPort,
            TossPaymentsValidator validator
    ) {
        this.billingKeyCrypto = billingKeyCrypto;
        this.savedPaymentMethodPort = savedPaymentMethodPort;
        this.validator = validator;
    }

    /**
     * PG로부터 발급받은 평문 빌링키를 즉시 암호화하여 {@link SavedPaymentMethodStatus#ACTIVE} 상태로
     * 영속화합니다.
     *
     * @param customerKey 가맹점 고객 식별자
     * @param methodType 토스페이먼츠 결제수단 유형
     * @param issueResponse 빌링키 발급 API 응답 DTO
     * @return 암호화 저장된 {@link SavedPaymentMethod}
     */
    SavedPaymentMethod saveIssuedBillingKey(
            String customerKey,
            TossPaymentsMethodType methodType,
            TossPaymentsBillingIssueResponse issueResponse
    ) {
        String encryptedBillingKey = billingKeyCrypto.encrypt(issueResponse.billingKey());
        String bankCode = issueResponse.transfer() != null ? issueResponse.transfer().bankCode() : null;
        SavedPaymentMethod savedMethod = new SavedPaymentMethod(
                UUID.randomUUID().toString(),
                customerKey,
                methodType,
                encryptedBillingKey,
                bankCode,
                SavedPaymentMethodStatus.ACTIVE,
                issueResponse.authenticatedAt()
        );
        return savedPaymentMethodPort.save(savedMethod);
    }

    /**
     * 기저장 결제수단 ID로 수단을 조회해 빌링 지원 여부, 활성 상태, 고객 소유권 일치 여부를 검증하고
     * 평문 빌링키를 복호화해 과금 대상 정보를 반환합니다.
     *
     * @param savedPaymentMethodId 저장 결제수단 식별자
     * @param requestedCustomerKey 요청에 전달된 고객 식별자(선택)
     * @return 복호화된 빌링키와 고객 식별자가 담긴 {@link PreparedBillingTarget}
     */
    PreparedBillingTarget resolveActiveBillingTarget(String savedPaymentMethodId, String requestedCustomerKey) {
        SavedPaymentMethod savedMethod = savedPaymentMethodPort.findById(savedPaymentMethodId)
                .orElseThrow(() -> new PgBusinessException(
                        "PAYMENT_METHOD_NOT_FOUND",
                        "Saved payment method not found: " + savedPaymentMethodId,
                        false,
                        PaymentErrorAction.NONE
                ));

        validator.requireBillingCapableMethod(savedMethod.methodType());
        if (savedMethod.status() != SavedPaymentMethodStatus.ACTIVE) {
            throw new PgBusinessException(
                    "INACTIVE_PAYMENT_METHOD",
                    "Saved payment method is inactive: " + savedMethod.id(),
                    false,
                    PaymentErrorAction.REINITIATE_PAYMENT
            );
        }

        String resolvedCustomerKey = resolveCustomerKey(savedMethod, requestedCustomerKey);
        String plainBillingKey = billingKeyCrypto.decrypt(savedMethod.encryptedBillingKey());
        return new PreparedBillingTarget(plainBillingKey, savedMethod.id(), resolvedCustomerKey);
    }

    /**
     * 저장된 결제수단의 소유자 {@code customerKey}와 요청 {@code customerKey}의 일치 여부를 검증하고
     * 최종 사용할 고객 식별자를 확정합니다.
     *
     * @param savedMethod 조회된 저장 결제수단 도메인 모델
     * @param requestedCustomerKey 요청에 전달된 고객 식별자(선택)
     * @return 확정된 가맹점 고객 식별자
     */
    private String resolveCustomerKey(SavedPaymentMethod savedMethod, String requestedCustomerKey) {
        if (StringUtils.hasText(requestedCustomerKey)
                && !Objects.equals(savedMethod.customerKey(), requestedCustomerKey)) {
            throw new PgBusinessException(
                    "CUSTOMER_KEY_MISMATCH",
                    "customerKey does not match saved payment method owner",
                    false,
                    PaymentErrorAction.NONE
            );
        }
        String resolvedCustomerKey = StringUtils.hasText(requestedCustomerKey)
                ? requestedCustomerKey
                : savedMethod.customerKey();
        if (!StringUtils.hasText(resolvedCustomerKey)) {
            throw new PgBusinessException(
                    "MISSING_CUSTOMER_KEY",
                    "customerKey is required for billing charge",
                    false,
                    PaymentErrorAction.NONE
            );
        }
        return resolvedCustomerKey;
    }

    /**
     * 빌링 자동결제 호출에 필요한 복호화 빌링키, 저장 수단 ID 및 확정 고객 키를 전달하는
     * 패키지 내부 불변 레코드입니다.
     *
     * <p>{@link #toString()} 출력 시 평문 {@code plainBillingKey}는 {@code [MASKED]} 처리됩니다.
     *
     * @param plainBillingKey 복호화된 평문 빌링키
     * @param savedPaymentMethodId 저장 결제수단 ID
     * @param customerKey 확정된 가맹점 고객 식별자
     */
    record PreparedBillingTarget(
            String plainBillingKey,
            String savedPaymentMethodId,
            String customerKey
    ) {

        /**
         * 평문 빌링키가 로그 등에 노출되지 않도록 마스킹한 문자열 표현을 반환합니다.
         *
         * @return 빌링키가 마스킹된 대상 정보 문자열
         */
        @Override
        public String toString() {
            return "PreparedBillingTarget["
                    + "plainBillingKey=[MASKED]"
                    + ", savedPaymentMethodId=" + savedPaymentMethodId
                    + ", customerKey=" + customerKey
                    + ']';
        }
    }
}
