package com.nebp.pginterface.v2.core.domain;

/**
 * 호스트 서비스로부터 PG 어댑터로 전달되는 PG 독립 결제 실행 커맨드 레코드입니다.
 *
 * <p>일반결제 승인({@code PAY_NOW}), 결제수단 등록 및 선택적 즉시결제({@code REGISTER_METHOD}),
 * 기등록 결제수단 과금({@code CHARGE_SAVED}) 요청에 필요한 매개변수를 통합 보유하며,
 * {@link #toString()} 출력 시 민감 토큰 {@code authKey}는 마스킹됩니다.
 *
 * @param methodType PG 독립 결제수단 유형({@link PaymentMethodType})
 * @param mode 실행 모드
 * @param paymentKey 일반결제 승인용 PG 결제 키
 * @param authKey 빌링키 발급용 1회성 인증 키
 * @param customerKey 가맹점 고객 식별자
 * @param savedPaymentMethodId 기저장 결제수단 식별자
 * @param orderId 주문 번호
 * @param orderName 주문명
 * @param expectedAmount 원장 기준 기대 금액
 * @param amount 실제 요청 결제 금액
 * @param customerEmail 고객 이메일
 * @param customerName 고객명
 * @param chargeImmediately {@code REGISTER_METHOD} 모드에서 수단 등록 직후 즉시 결제 수행 여부
 */
public record PaymentIntentCommand(
        PaymentMethodType methodType,
        PaymentExecutionMode mode,
        String paymentKey,
        String authKey,
        String customerKey,
        String savedPaymentMethodId,
        String orderId,
        String orderName,
        Long expectedAmount,
        Long amount,
        String customerEmail,
        String customerName,
        boolean chargeImmediately
) {

    /**
     * 결제창 인증이 끝난 일반결제 건을 즉시 승인하기 위한 커맨드를 생성합니다.
     *
     * @param methodType 결제수단 유형
     * @param paymentKey PG 결제 키
     * @param orderId 주문 번호
     * @param expectedAmount 원장 기대 금액
     * @param amount 요청 승인 금액
     * @return {@code PAY_NOW} 모드의 {@link PaymentIntentCommand}
     */
    public static PaymentIntentCommand payNow(
            PaymentMethodType methodType,
            String paymentKey,
            String orderId,
            long expectedAmount,
            long amount
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.PAY_NOW,
                paymentKey,
                null,
                null,
                null,
                orderId,
                null,
                expectedAmount,
                amount,
                null,
                null,
                false
        );
    }

    /**
     * 결제 승인 없이 결제수단(빌링키) 발급 및 저장만 수행하는 커맨드를 생성합니다.
     *
     * @param methodType 결제수단 유형
     * @param authKey 빌링키 발급용 1회성 인증 키
     * @param customerKey 고객 식별자
     * @return 등록 전용 {@code REGISTER_METHOD} 모드의 {@link PaymentIntentCommand}
     */
    public static PaymentIntentCommand registerMethodOnly(
            PaymentMethodType methodType,
            String authKey,
            String customerKey
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.REGISTER_METHOD,
                null,
                authKey,
                customerKey,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false
        );
    }

    /**
     * 결제수단(빌링키) 등록과 동시에 초회 결제를 즉시 승인하는 커맨드를 생성합니다.
     *
     * @param methodType 결제수단 유형
     * @param authKey 빌링키 발급용 1회성 인증 키
     * @param customerKey 고객 식별자
     * @param orderId 주문 번호
     * @param orderName 주문명
     * @param expectedAmount 원장 기대 금액
     * @param amount 요청 결제 금액
     * @param customerEmail 고객 이메일
     * @param customerName 고객명
     * @return 등록 후 즉시결제를 수행하는 {@code REGISTER_METHOD} 커맨드
     */
    public static PaymentIntentCommand registerMethodAndCharge(
            PaymentMethodType methodType,
            String authKey,
            String customerKey,
            String orderId,
            String orderName,
            long expectedAmount,
            long amount,
            String customerEmail,
            String customerName
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.REGISTER_METHOD,
                null,
                authKey,
                customerKey,
                null,
                orderId,
                orderName,
                expectedAmount,
                amount,
                customerEmail,
                customerName,
                true
        );
    }

    /**
     * 이미 저장된 결제수단(암호화된 빌링키)으로 자동 결제를 요청하는 커맨드를 생성합니다.
     *
     * @param methodType 결제수단 유형
     * @param savedPaymentMethodId 저장 결제수단 ID
     * @param customerKey 고객 식별자
     * @param orderId 주문 번호
     * @param orderName 주문명
     * @param expectedAmount 원장 기대 금액
     * @param amount 요청 결제 금액
     * @param customerEmail 고객 이메일
     * @param customerName 고객명
     * @return {@code CHARGE_SAVED} 모드의 {@link PaymentIntentCommand}
     */
    public static PaymentIntentCommand chargeSaved(
            PaymentMethodType methodType,
            String savedPaymentMethodId,
            String customerKey,
            String orderId,
            String orderName,
            long expectedAmount,
            long amount,
            String customerEmail,
            String customerName
    ) {
        return new PaymentIntentCommand(
                methodType,
                PaymentExecutionMode.CHARGE_SAVED,
                null,
                null,
                customerKey,
                savedPaymentMethodId,
                orderId,
                orderName,
                expectedAmount,
                amount,
                customerEmail,
                customerName,
                false
        );
    }

    /**
     * 로그 출력 시 {@code authKey} 민감정보를 {@code [MASKED]}로 치환한 문자열 표현을 반환합니다.
     *
     * @return 민감 키가 마스킹된 커맨드 문자열
     */
    @Override
    public String toString() {
        return "PaymentIntentCommand["
                + "methodType=" + methodType
                + ", mode=" + mode
                + ", paymentKey=" + paymentKey
                + ", authKey=" + (authKey != null ? "[MASKED]" : null)
                + ", customerKey=" + customerKey
                + ", savedPaymentMethodId=" + savedPaymentMethodId
                + ", orderId=" + orderId
                + ", orderName=" + orderName
                + ", expectedAmount=" + expectedAmount
                + ", amount=" + amount
                + ", customerEmail=" + customerEmail
                + ", customerName=" + customerName
                + ", chargeImmediately=" + chargeImmediately
                + ']';
    }
}
