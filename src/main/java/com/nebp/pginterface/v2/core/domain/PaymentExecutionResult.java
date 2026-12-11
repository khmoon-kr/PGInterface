package com.nebp.pginterface.v2.core.domain;

import java.util.Optional;

/**
 * PG 결제 승인, 수단 등록, 취소 및 거래 대사 결과를 코어 도메인 모델로 표준화해 반환하는
 * 불변 결과 레코드입니다.
 *
 * <p>특정 공급사의 원본 응답 객체는 {@code rawResponse}로 보관하고,
 * {@link #rawResponseAs(Class)}를 통해서만 안전하게 타입 변환하여 {@code v2.core}가
 * {@code v2.provider.*} DTO에 직접 의존하지 않도록 분리합니다.
 *
 * @param status 결제 처리 결과 상태
 * @param reconcileState 거래 대사 확정 여부 상태
 * @param orderId 가맹점 주문 번호
 * @param paymentKey PG 거래 고유 키
 * @param approvedAmount 총 승인(또는 거래) 금액
 * @param balanceAmount 취소 가능 잔액
 * @param savedPaymentMethodId 등록 또는 사용된 저장 결제수단 ID
 * @param rawResponse 공급사 원본 응답 객체
 * @param unresolvedReason 미확정({@code UNKNOWN}) 상태 발생 시 마스킹된 원인 설명
 */
public record PaymentExecutionResult(
        PaymentResultStatus status,
        ReconcileState reconcileState,
        String orderId,
        String paymentKey,
        Long approvedAmount,
        Long balanceAmount,
        String savedPaymentMethodId,
        Object rawResponse,
        String unresolvedReason
) {

    /**
     * 결제가 정상 승인되고 대사가 확정된 결과 객체를 생성합니다.
     *
     * @param orderId 주문 번호
     * @param paymentKey PG 결제 키
     * @param totalAmount 총 승인 금액
     * @param balanceAmount 취소 가능 잔액
     * @param savedPaymentMethodId 사용된 저장 결제수단 ID(일반결제 시 {@code null})
     * @param rawResponse 공급사 원본 응답 객체
     * @return 승인 완료 상태의 {@link PaymentExecutionResult}
     */
    public static PaymentExecutionResult approved(
            String orderId,
            String paymentKey,
            Long totalAmount,
            Long balanceAmount,
            String savedPaymentMethodId,
            Object rawResponse
    ) {
        return new PaymentExecutionResult(
                PaymentResultStatus.APPROVED,
                ReconcileState.CONFIRMED,
                orderId,
                paymentKey,
                totalAmount,
                balanceAmount,
                savedPaymentMethodId,
                rawResponse,
                null
        );
    }

    /**
     * 결제 승인 없이 결제수단(빌링키) 등록만 완료된 결과 객체를 생성합니다.
     *
     * @param savedPaymentMethodId 저장된 결제수단 ID
     * @return 수단 등록 완료 상태의 {@link PaymentExecutionResult}
     */
    public static PaymentExecutionResult methodRegistered(String savedPaymentMethodId) {
        return new PaymentExecutionResult(
                PaymentResultStatus.METHOD_REGISTERED,
                ReconcileState.CONFIRMED,
                null,
                null,
                null,
                null,
                savedPaymentMethodId,
                null,
                null
        );
    }

    /**
     * 전액 취소 또는 부분 취소가 완료된 결과 객체를 생성합니다.
     *
     * @param cancelStatus 취소 상태({@code CANCELED} 또는 {@code PARTIAL_CANCELED})
     * @param orderId 주문 번호
     * @param paymentKey PG 결제 키
     * @param totalAmount 원 결제 총 금액
     * @param balanceAmount 취소 후 남은 잔액
     * @param savedPaymentMethodId 연관된 저장 결제수단 ID(없으면 {@code null})
     * @param rawResponse 공급사 원본 응답 객체
     * @return 취소 확정 상태의 {@link PaymentExecutionResult}
     */
    public static PaymentExecutionResult canceled(
            PaymentResultStatus cancelStatus,
            String orderId,
            String paymentKey,
            Long totalAmount,
            Long balanceAmount,
            String savedPaymentMethodId,
            Object rawResponse
    ) {
        return new PaymentExecutionResult(
                cancelStatus,
                ReconcileState.CONFIRMED,
                orderId,
                paymentKey,
                totalAmount,
                balanceAmount,
                savedPaymentMethodId,
                rawResponse,
                null
        );
    }

    /**
     * 타임아웃이나 {@code 5xx} 오류 등으로 최종 승인·취소 여부를 확정할 수 없어 대사 대기 상태로
     * 전환된 결과 객체를 생성합니다.
     *
     * @param orderId 주문 번호
     * @param paymentKey PG 결제 키(알 수 없는 경우 {@code null})
     * @param savedPaymentMethodId 사용 시도한 저장 결제수단 ID(없으면 {@code null})
     * @param unresolvedReason 민감정보가 마스킹된 미확정 사유
     * @return {@code UNKNOWN} / {@code PENDING_RECONCILE} 상태의 {@link PaymentExecutionResult}
     */
    public static PaymentExecutionResult unknown(
            String orderId,
            String paymentKey,
            String savedPaymentMethodId,
            String unresolvedReason
    ) {
        return new PaymentExecutionResult(
                PaymentResultStatus.UNKNOWN,
                ReconcileState.PENDING_RECONCILE,
                orderId,
                paymentKey,
                null,
                null,
                savedPaymentMethodId,
                null,
                unresolvedReason
        );
    }

    /**
     * PG 거래 대사 조회 결과 해당 주문 건이 존재하지 않음을 나타내는 결과 객체를 생성합니다.
     *
     * @param orderId 조회한 주문 번호
     * @return {@code NOT_FOUND} 상태의 {@link PaymentExecutionResult}
     */
    public static PaymentExecutionResult notFound(String orderId) {
        return new PaymentExecutionResult(
                PaymentResultStatus.NOT_FOUND,
                ReconcileState.CONFIRMED,
                orderId,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    /**
     * 보관 중인 공급사 원본 응답 객체를 지정한 타입으로 안전하게 캐스팅해 반환합니다.
     *
     * @param type 변환하려는 대상 클래스 타입
     * @param <T> 대상 응답 DTO 타입
     * @return 타입이 일치하면 변환된 응답 {@link Optional}, 일치하지 않거나 {@code null}이면 빈 {@link Optional}
     */
    public <T> Optional<T> rawResponseAs(Class<T> type) {
        if (type != null && type.isInstance(rawResponse)) {
            return Optional.of(type.cast(rawResponse));
        }
        return Optional.empty();
    }
}
