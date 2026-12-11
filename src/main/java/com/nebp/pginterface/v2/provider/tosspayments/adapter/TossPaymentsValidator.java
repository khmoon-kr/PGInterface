package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.PaymentIntentCommand;
import com.nebp.pginterface.v2.core.domain.PaymentMethodType;
import com.nebp.pginterface.v2.core.domain.PgCredentials;
import com.nebp.pginterface.v2.core.exception.PaymentAmountMismatchException;
import com.nebp.pginterface.v2.core.exception.PaymentErrorAction;
import com.nebp.pginterface.v2.core.exception.PgBusinessException;
import com.nebp.pginterface.v2.provider.tosspayments.domain.TossPaymentsMethodType;
import java.util.Objects;
import org.springframework.util.StringUtils;

/**
 * 토스페이먼츠 어댑터 실행 전 인증 정보, 결제 의도 커맨드, 지원 결제수단, 취소 입력값 및
 * 원장 금액 일치 여부를 사전 검증하는 단일 책임 검증기입니다.
 */
final class TossPaymentsValidator {

    /**
     * 요청 앞단에서 전달된 스토어별 {@link PgCredentials}가 {@code null}이 아니며
     * 시크릿 키가 비어 있지 않은지 검증합니다.
     *
     * @param credentials 검증할 스토어별 PG API 동적 인증 정보
     */
    void validateCredentials(PgCredentials credentials) {
        Objects.requireNonNull(credentials, "credentials must not be null");
        requireNonBlank(credentials.secretKey(), "secretKey");
    }

    /**
     * 결제 의도 커맨드 기본 헤더({@code intent}, {@code methodType}, {@code mode})가 모두 유효하며
     * 토스페이먼츠 지원 수단인지 검증합니다.
     *
     * @param intent 검증할 결제 의도 커맨드
     */
    void validateIntentHeader(PaymentIntentCommand intent) {
        Objects.requireNonNull(intent, "intent must not be null");
        Objects.requireNonNull(intent.methodType(), "methodType must not be null");
        Objects.requireNonNull(intent.mode(), "mode must not be null");
        requireTossPaymentsMethod(intent.methodType());
    }

    /**
     * 전달된 {@link PaymentMethodType}이 토스페이먼츠 전용 {@link TossPaymentsMethodType}인지 확인해 반환합니다.
     *
     * @param methodType 코어 결제수단 유형
     * @return 검증된 {@link TossPaymentsMethodType}
     */
    TossPaymentsMethodType requireTossPaymentsMethod(PaymentMethodType methodType) {
        if (methodType instanceof TossPaymentsMethodType tossPaymentsMethod) {
            return tossPaymentsMethod;
        }
        throw new PgBusinessException(
                "UNSUPPORTED_PAYMENT_METHOD",
                "Unsupported TossPayments methodType: " + (methodType != null ? methodType.code() : null),
                false,
                PaymentErrorAction.NONE
        );
    }

    /**
     * 빌링키 발급 및 저장 수단 결제 플로우가 {@link TossPaymentsMethodType#supportsBilling()}를 지원하는
     * 결제수단(예: {@code QUICK_TRANSFER})에 대해서만 요청되었는지 검증합니다.
     *
     * @param methodType 검증할 결제수단 유형
     * @return 빌링 지원이 확인된 {@link TossPaymentsMethodType}
     */
    TossPaymentsMethodType requireBillingCapableMethod(PaymentMethodType methodType) {
        TossPaymentsMethodType tossPaymentsMethod = requireTossPaymentsMethod(methodType);
        if (!tossPaymentsMethod.supportsBilling()) {
            throw new PgBusinessException(
                    "UNSUPPORTED_BILLING_METHOD",
                    "Billing registration and saved-method charging are not supported for "
                            + tossPaymentsMethod.code(),
                    false,
                    PaymentErrorAction.NONE
            );
        }
        return tossPaymentsMethod;
    }

    /**
     * 결제 취소 API 호출 전 {@code paymentKey}, {@code cancelReason} 및 양수 취소 금액을 검증합니다.
     *
     * @param paymentKey 취소할 PG 결제 키
     * @param cancelReason 취소 사유
     * @param cancelAmount 부분 취소 금액(전액 취소 시 {@code null})
     */
    void validateCancelInput(String paymentKey, String cancelReason, Long cancelAmount) {
        requireNonBlank(paymentKey, "paymentKey");
        requireNonBlank(cancelReason, "cancelReason");
        if (cancelAmount != null && cancelAmount <= 0) {
            throw new PgBusinessException(
                    "INVALID_CANCEL_AMOUNT",
                    "cancelAmount must be positive when provided",
                    false,
                    PaymentErrorAction.NONE
            );
        }
    }

    /**
     * 원장 기대 금액과 요청 결제 금액이 모두 양수이며 정확히 일치하는지 사전 검증합니다.
     *
     * @param expectedAmount 원장 기대 금액
     * @param actualAmount 실제 요청 금액
     */
    void validateAmount(Long expectedAmount, Long actualAmount) {
        if (expectedAmount == null || actualAmount == null) {
            throw new PaymentAmountMismatchException(
                    "Both expectedAmount and amount are required",
                    expectedAmount != null ? expectedAmount : 0L,
                    actualAmount != null ? actualAmount : 0L
            );
        }
        if (expectedAmount <= 0 || actualAmount <= 0 || !expectedAmount.equals(actualAmount)) {
            throw new PaymentAmountMismatchException(expectedAmount, actualAmount);
        }
    }

    /**
     * 필수 문자열 파라미터가 {@code null}이거나 공백뿐이 아닌지 검증합니다.
     *
     * @param value 검증할 문자열
     * @param fieldName 예외 메시지에 포함할 필드명
     */
    void requireNonBlank(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new PgBusinessException(
                    "INVALID_REQUEST",
                    fieldName + " must not be blank",
                    false,
                    PaymentErrorAction.NONE
            );
        }
    }
}
