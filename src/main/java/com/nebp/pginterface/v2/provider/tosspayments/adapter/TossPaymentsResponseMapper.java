package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.PaymentResultStatus;
import com.nebp.pginterface.v2.core.exception.PaymentAmountMismatchException;
import com.nebp.pginterface.v2.core.exception.PaymentErrorAction;
import com.nebp.pginterface.v2.core.exception.PgBusinessException;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsPaymentResponse;

/**
 * 토스페이먼츠 API 응답({@link TossPaymentsPaymentResponse})의 사후 금액 검증 및 거래 상태 분기를 수행해
 * 코어 {@link PaymentExecutionResult}로 변환하는 단일 책임 매퍼입니다.
 */
final class TossPaymentsResponseMapper {

    /**
     * 승인 응답 DTO의 총액과 원장 기대 금액 일치 여부를 재검증하고, 거래 상태({@code DONE},
     * {@code ABORTED}/{@code EXPIRED}, 비종결 상태)에 따라 코어 결과를 생성합니다.
     *
     * @param payment PG 결제 응답 DTO
     * @param expectedOrderId 기대 주문 번호
     * @param expectedAmount 원장 기대 금액(대사 시 {@code null} 가능)
     * @param savedPaymentMethodId 사용된 저장 결제수단 ID(없으면 {@code null})
     * @return 검증·매핑된 {@link PaymentExecutionResult}
     */
    PaymentExecutionResult toApprovedOrUnknown(
            TossPaymentsPaymentResponse payment,
            String expectedOrderId,
            Long expectedAmount,
            String savedPaymentMethodId
    ) {
        if (payment == null) {
            return PaymentExecutionResult.unknown(
                    expectedOrderId,
                    null,
                    savedPaymentMethodId,
                    "Empty PG payment response"
            );
        }
        verifyApprovedAmount(payment, expectedAmount);

        String status = payment.status();
        if ("DONE".equalsIgnoreCase(status)) {
            return PaymentExecutionResult.approved(
                    payment.orderId(),
                    payment.paymentKey(),
                    payment.totalAmount(),
                    payment.balanceAmount(),
                    savedPaymentMethodId,
                    payment
            );
        }
        if ("ABORTED".equalsIgnoreCase(status) || "EXPIRED".equalsIgnoreCase(status)) {
            throw new PgBusinessException(
                    "PAYMENT_NOT_APPROVED",
                    "PG returned terminal non-approved status: " + status,
                    false,
                    PaymentErrorAction.REINITIATE_PAYMENT
            );
        }
        return PaymentExecutionResult.unknown(
                payment.orderId() != null ? payment.orderId() : expectedOrderId,
                payment.paymentKey(),
                savedPaymentMethodId,
                "Non-terminal PG status: " + status
        );
    }

    /**
     * 결제 취소 API 응답 DTO를 전액 취소 또는 부분 취소 코어 결과로 변환합니다.
     *
     * @param response PG 취소 응답 DTO
     * @param orderId 연관 가맹점 주문 번호(응답 누락 시 미확정 기록용)
     * @param paymentKey PG 결제 키
     * @return 취소 확정 또는 {@code UNKNOWN} 상태의 {@link PaymentExecutionResult}
     */
    PaymentExecutionResult toCancelResult(TossPaymentsPaymentResponse response, String orderId, String paymentKey) {
        if (response == null) {
            return PaymentExecutionResult.unknown(orderId, paymentKey, null, "Empty PG cancel response");
        }
        PaymentResultStatus cancelStatus = "PARTIAL_CANCELED".equalsIgnoreCase(response.status())
                ? PaymentResultStatus.PARTIAL_CANCELED
                : PaymentResultStatus.CANCELED;
        return PaymentExecutionResult.canceled(
                cancelStatus,
                response.orderId(),
                response.paymentKey(),
                response.totalAmount(),
                response.balanceAmount(),
                null,
                response
        );
    }

    /**
     * 주문 번호 조회 응답 DTO를 취소·승인·미존재 상태의 코어 결과로 변환합니다.
     *
     * @param orderId 조회한 주문 번호
     * @param payment 조회 응답 DTO
     * @param expectedAmount 원장 기대 금액(일반 대사 시 {@code null})
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @return 매핑된 {@link PaymentExecutionResult}
     */
    PaymentExecutionResult toQueriedResult(
            String orderId,
            TossPaymentsPaymentResponse payment,
            Long expectedAmount,
            String savedPaymentMethodId
    ) {
        if (payment == null) {
            return expectedAmount != null
                    ? PaymentExecutionResult.unknown(orderId, null, savedPaymentMethodId, "Empty PG payment response")
                    : PaymentExecutionResult.notFound(orderId);
        }
        String status = payment.status();
        if ("CANCELED".equalsIgnoreCase(status) || "PARTIAL_CANCELED".equalsIgnoreCase(status)) {
            PaymentResultStatus resultStatus = "PARTIAL_CANCELED".equalsIgnoreCase(status)
                    ? PaymentResultStatus.PARTIAL_CANCELED
                    : PaymentResultStatus.CANCELED;
            return PaymentExecutionResult.canceled(
                    resultStatus,
                    payment.orderId(),
                    payment.paymentKey(),
                    payment.totalAmount(),
                    payment.balanceAmount(),
                    savedPaymentMethodId,
                    payment
            );
        }
        return toApprovedOrUnknown(payment, orderId, expectedAmount, savedPaymentMethodId);
    }

    /**
     * 원장 기대 금액이 지정된 경우 PG 응답 총액과 정확히 일치하는지 검증합니다.
     *
     * @param payment PG 결제 응답 DTO
     * @param expectedAmount 원장 기대 금액
     */
    private void verifyApprovedAmount(TossPaymentsPaymentResponse payment, Long expectedAmount) {
        if (expectedAmount == null) {
            return;
        }
        Long actualTotal = payment.totalAmount();
        if (actualTotal == null || !expectedAmount.equals(actualTotal)) {
            throw new PaymentAmountMismatchException(expectedAmount, actualTotal != null ? actualTotal : 0L);
        }
    }
}
