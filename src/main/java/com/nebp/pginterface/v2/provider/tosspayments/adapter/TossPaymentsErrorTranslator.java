package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodPort;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodStatus;
import com.nebp.pginterface.v2.core.exception.PaymentErrorAction;
import com.nebp.pginterface.v2.core.exception.PgBusinessException;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsErrorCode;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;

/**
 * 토스페이먼츠 API 호출 중 발생한 네트워크 타임아웃·{@code 5xx}·{@code 4xx} 오류를
 * 마스킹된 미확정({@code UNKNOWN}) 결과 또는 도메인 비즈니스 예외({@link PgBusinessException})로
 * 번역하고, 빌링키 무효·삭제 오류 시 저장 수단 상태를 {@code INACTIVE}로 전환하는 단일 책임 클래스입니다.
 */
final class TossPaymentsErrorTranslator {

    private final SavedPaymentMethodPort savedPaymentMethodPort;

    /**
     * 무효·삭제 빌링키 상태 전환에 사용할 저장 결제수단 포트를 주입받아 번역기를 생성합니다.
     *
     * @param savedPaymentMethodPort 저장 결제수단 영속화 포트
     */
    TossPaymentsErrorTranslator(SavedPaymentMethodPort savedPaymentMethodPort) {
        this.savedPaymentMethodPort = savedPaymentMethodPort;
    }

    /**
     * 네트워크 단절 또는 읽기 타임아웃({@link ResourceAccessException}) 발생 시 예외 메시지를 마스킹해
     * {@code UNKNOWN}({@code PENDING_RECONCILE}) 결과로 변환합니다.
     *
     * @param operation 오류 발생 작업 이름(예: {@code confirm}, {@code cancel})
     * @param orderId 주문 번호
     * @param paymentKey PG 결제 키(없으면 {@code null})
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @param ex 발생한 {@link ResourceAccessException}
     * @return {@code UNKNOWN} 상태의 {@link PaymentExecutionResult}
     */
    PaymentExecutionResult toNetworkUnknown(
            String operation,
            String orderId,
            String paymentKey,
            String savedPaymentMethodId,
            ResourceAccessException ex
    ) {
        return PaymentExecutionResult.unknown(
                orderId,
                paymentKey,
                savedPaymentMethodId,
                "Network/timeout error during " + operation + ": " + SensitiveDataMasker.maskFreeText(ex.getMessage())
        );
    }

    /**
     * PG HTTP {@code 5xx} 오류 응답을 실패 확정 대신 {@code UNKNOWN}({@code PENDING_RECONCILE}) 결과로
     * 변환합니다.
     *
     * @param operation 오류 발생 작업 이름
     * @param orderId 주문 번호
     * @param paymentKey PG 결제 키(없으면 {@code null})
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @param ex 발생한 {@link TossPaymentsApiException}
     * @return {@code UNKNOWN} 상태의 {@link PaymentExecutionResult}
     */
    PaymentExecutionResult toServerUnknown(
            String operation,
            String orderId,
            String paymentKey,
            String savedPaymentMethodId,
            TossPaymentsApiException ex
    ) {
        String reason = "PG 5xx error during " + operation + " [" + ex.getHttpStatus().value() + "] "
                + ex.getErrorCode() + ": " + SensitiveDataMasker.maskFreeText(ex.getErrorMessage());
        return PaymentExecutionResult.unknown(orderId, paymentKey, savedPaymentMethodId, reason);
    }

    /**
     * PG API 호출 중 발생한 예외가 {@code 5xx} 서버 오류이면 {@code UNKNOWN}({@code PENDING_RECONCILE})
     * 결과를 반환하고, {@code 4xx} 클라이언트 오류이면 {@link #translate4xx}로 변환해 예외를 발생시킵니다.
     *
     * @param operation 오류 발생 작업 이름
     * @param orderId 주문 번호(없으면 {@code null})
     * @param paymentKey PG 결제 키(없으면 {@code null})
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @param ex 발생한 {@link TossPaymentsApiException}
     * @return {@code 5xx}인 경우 {@code UNKNOWN} 상태의 {@link PaymentExecutionResult}
     */
    PaymentExecutionResult handleApiErrorOrThrow4xx(
            String operation,
            String orderId,
            String paymentKey,
            String savedPaymentMethodId,
            TossPaymentsApiException ex
    ) {
        if (ex.is5xxServerError()) {
            return toServerUnknown(operation, orderId, paymentKey, savedPaymentMethodId, ex);
        }
        throw translate4xx(ex, savedPaymentMethodId);
    }

    /**
     * {@code 4xx} {@link TossPaymentsApiException}을 {@link TossPaymentsErrorCode} 정의에 따라 재시도 여부와
     * 후속 조치가 설정된 {@link PgBusinessException}으로 번역합니다.
     *
     * @param ex 토스페이먼츠 API 4xx 예외
     * @param savedPaymentMethodId 비활성화 대상 저장 결제수단 ID(없으면 {@code null})
     * @return 번역된 {@link PgBusinessException}
     */
    PgBusinessException translate4xx(TossPaymentsApiException ex, String savedPaymentMethodId) {
        TossPaymentsErrorCode matched = TossPaymentsErrorCode.fromCode(ex.getErrorCode()).orElse(null);
        if (matched == null) {
            return new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.NONE,
                    ex
            );
        }

        return switch (matched) {
            case INVALID_BILLING_KEY, DELETED_BILLING_KEY ->
                    deactivateMethodAndBuildException(ex, savedPaymentMethodId);
            case NOT_FOUND_PAYMENT_SESSION -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.REINITIATE_PAYMENT,
                    ex
            );
            case NOT_CANCELABLE_AMOUNT, NOT_CANCELABLE_PAYMENT -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.FALLBACK_MANUAL_REFUND,
                    ex
            );
            case PROVIDER_ERROR, FAILED_INTERNAL_SYSTEM_PROCESSING -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    true,
                    PaymentErrorAction.EVALUATE_RETRY,
                    ex
            );
            case ALREADY_PROCESSED_PAYMENT -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.IDEMPOTENT_LOOKUP,
                    ex
            );
        };
    }

    /**
     * 무효·삭제 빌링키 오류 발생 시 연관 저장 결제수단을 {@code INACTIVE}로 전환한 뒤
     * {@link PaymentErrorAction#DEACTIVATE_PAYMENT_METHOD} 예외를 생성합니다.
     *
     * @param ex 토스페이먼츠 API 4xx 예외
     * @param savedPaymentMethodId 비활성화할 저장 결제수단 ID(없으면 {@code null})
     * @return {@code DEACTIVATE_PAYMENT_METHOD} 액션을 가진 {@link PgBusinessException}
     */
    private PgBusinessException deactivateMethodAndBuildException(
            TossPaymentsApiException ex,
            String savedPaymentMethodId
    ) {
        if (StringUtils.hasText(savedPaymentMethodId)) {
            savedPaymentMethodPort.updateStatus(savedPaymentMethodId, SavedPaymentMethodStatus.INACTIVE);
        }
        return new PgBusinessException(
                ex.getErrorCode(),
                ex.getErrorMessage(),
                false,
                PaymentErrorAction.DEACTIVATE_PAYMENT_METHOD,
                ex
        );
    }
}
