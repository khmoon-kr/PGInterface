package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.stripe.model.StripeAutomaticPaymentMethodsOption;
import com.nebp.pginterface.v2.provider.stripe.model.StripeCardPaymentMethodOption;
import java.util.List;
import java.util.Map;
import org.springframework.util.StringUtils;

/**
 * 스트라이프 {@code POST /v1/payment_intents} 생성 요청 본문 레코드입니다.
 *
 * <p>프론트엔드 Payment Element용 인텐트 생성, 서버 측 {@code confirm=true} 즉시 승인(CIT),
 * 향후 재결제용 카드 저장({@code setup_future_usage=off_session}), 수동 매입({@code capture_method=manual}) 및
 * 저장된 고객·결제수단 기반 정기 과금({@code off_session=true, confirm=true} MIT)을 모두 1:1로 표현합니다.
 *
 * @param amount 최소 통화 단위 양수 결제 금액(예: USD 센트 {@code 1000}, KRW 원 {@code 15000}, 필수)
 * @param currency 3자리 소문자 ISO 통화 코드(예: {@code usd}, {@code krw}, 필수)
 * @param customer 연결할 스트라이프 고객 식별자({@code cus_...}, 선택)
 * @param paymentMethod 결제에 사용할 {@code PaymentMethod} 식별자({@code pm_...}, 선택)
 * @param confirm 생성과 동시에 승인 확정을 시도할지 여부(선택)
 * @param offSession 고객이 결제 화면에 부재한 오프세션(MIT 정기 과금) 여부(선택)
 * @param captureMethod 매입 방식({@code automatic}, {@code automatic_async}, {@code manual}, 선택)
 * @param setupFutureUsage 결제 완료 후 수단 저장 용도({@code on_session}, {@code off_session}, 선택)
 * @param returnUrl 3DS·리다이렉트 인증 완료 후 복귀할 URL(선택)
 * @param description 거래 설명 문자열(선택)
 * @param statementDescriptor 카드 명세서 표시 문구(선택)
 * @param statementDescriptorSuffix 카드 명세서 접미 문구(선택)
 * @param receiptEmail 영수증 발송 이메일 주소(선택)
 * @param automaticPaymentMethods 자동 결제수단 활성화 옵션(선택)
 * @param cardOptions 카드 3D Secure 등 {@code payment_method_options[card]} 옵션(선택)
 * @param paymentMethodTypes 명시적 허용 결제수단 타입 목록(예: {@code ["card"]}, 선택)
 * @param metadata 가맹점 원장 주문번호 등을 기록할 키-값 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripePaymentIntentCreateRequest(
        Long amount,
        String currency,
        String customer,
        String paymentMethod,
        Boolean confirm,
        Boolean offSession,
        String captureMethod,
        String setupFutureUsage,
        String returnUrl,
        String description,
        String statementDescriptor,
        String statementDescriptorSuffix,
        String receiptEmail,
        StripeAutomaticPaymentMethodsOption automaticPaymentMethods,
        StripeCardPaymentMethodOption cardOptions,
        List<String> paymentMethodTypes,
        Map<String, String> metadata
) {

    /**
     * 필수 금액·통화 유효성을 검증하고 리스트·맵 컬렉션을 불변 복사합니다.
     */
    public StripePaymentIntentCreateRequest {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (!StringUtils.hasText(currency)) {
            throw new IllegalArgumentException("currency must not be blank");
        }
        paymentMethodTypes = (paymentMethodTypes != null) ? List.copyOf(paymentMethodTypes) : null;
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }

    /**
     * 프론트엔드 Payment Element 연동용 자동 결제수단({@code automatic_payment_methods[enabled]=true})
     * PaymentIntent 생성 요청을 조립합니다.
     *
     * @param amount 최소 통화 단위 결제 금액(양수)
     * @param currency 3자리 ISO 통화 코드
     * @param customer 스트라이프 고객 식별자(선택)
     * @param setupFutureUsage 수단 저장 옵션({@code off_session} 등, 선택)
     * @param metadata 주문 메타데이터(선택)
     * @return 자동 결제수단 기반 생성 요청
     */
    public static StripePaymentIntentCreateRequest ofAutomatic(
            Long amount,
            String currency,
            String customer,
            String setupFutureUsage,
            Map<String, String> metadata
    ) {
        return new StripePaymentIntentCreateRequest(
                amount,
                currency,
                customer,
                null,
                null,
                null,
                null,
                setupFutureUsage,
                null,
                null,
                null,
                null,
                null,
                StripeAutomaticPaymentMethodsOption.ofEnabled(),
                null,
                null,
                metadata
        );
    }

    /**
     * 고객 온라인 결제(CIT)에서 지정된 {@code PaymentMethod}로 즉시 승인 확정({@code confirm=true})하는
     * 요청을 조립합니다.
     *
     * @param amount 최소 통화 단위 결제 금액(양수)
     * @param currency 3자리 ISO 통화 코드
     * @param customer 스트라이프 고객 식별자(선택)
     * @param paymentMethod 사용할 {@code pm_...} 식별자
     * @param captureMethod 매입 방식({@code automatic} 또는 {@code manual}, 선택)
     * @param setupFutureUsage 향후 재결제 저장 여부({@code off_session} 등, 선택)
     * @param returnUrl 3DS 인증 복귀 URL(선택)
     * @param cardOptions 카드 3DS 요청 옵션(선택)
     * @param metadata 주문 메타데이터(선택)
     * @return CIT 즉시 승인 확정 요청
     */
    public static StripePaymentIntentCreateRequest ofConfirmCard(
            Long amount,
            String currency,
            String customer,
            String paymentMethod,
            String captureMethod,
            String setupFutureUsage,
            String returnUrl,
            StripeCardPaymentMethodOption cardOptions,
            Map<String, String> metadata
    ) {
        return new StripePaymentIntentCreateRequest(
                amount,
                currency,
                customer,
                paymentMethod,
                Boolean.TRUE,
                null,
                captureMethod,
                setupFutureUsage,
                returnUrl,
                null,
                null,
                null,
                null,
                null,
                cardOptions,
                List.of("card"),
                metadata
        );
    }

    /**
     * 저장된 고객({@code cus_...})과 결제수단({@code pm_...})으로 오프세션 정기·재결제
     * ({@code confirm=true, off_session=true})를 요청하는 MIT 페이로드를 조립합니다.
     *
     * @param amount 최소 통화 단위 결제 금액(양수)
     * @param currency 3자리 ISO 통화 코드
     * @param customer 스트라이프 고객 식별자(필수 권장)
     * @param paymentMethod 고객에게 연결된 {@code PaymentMethod} 식별자(필수 권장)
     * @param metadata 주문 메타데이터(선택)
     * @return 오프세션 MIT 승인 요청
     */
    public static StripePaymentIntentCreateRequest ofOffSessionMit(
            Long amount,
            String currency,
            String customer,
            String paymentMethod,
            Map<String, String> metadata
    ) {
        return new StripePaymentIntentCreateRequest(
                amount,
                currency,
                customer,
                paymentMethod,
                Boolean.TRUE,
                Boolean.TRUE,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                metadata
        );
    }
}
