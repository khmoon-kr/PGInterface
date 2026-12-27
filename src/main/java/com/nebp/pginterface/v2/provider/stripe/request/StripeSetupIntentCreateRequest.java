package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.stripe.model.StripeAutomaticPaymentMethodsOption;
import com.nebp.pginterface.v2.provider.stripe.model.StripeCardPaymentMethodOption;
import java.util.List;
import java.util.Map;

/**
 * 스트라이프 {@code POST /v1/setup_intents} 비과금 결제수단 등록·인증(SetupIntent) 생성 요청 본문 레코드입니다.
 *
 * @param customer 결제수단을 연결할 스트라이프 고객 식별자({@code cus_...}, 선택)
 * @param paymentMethod 즉시 연결·인증할 {@code PaymentMethod} 식별자({@code pm_...}, 선택)
 * @param confirm 생성과 동시에 수단 등록 확정을 시도할지 여부(선택)
 * @param usage 향후 결제 사용 방식({@code off_session} 기본 또는 {@code on_session}, 선택)
 * @param returnUrl 3DS 인증 완료 후 복귀할 URL(선택)
 * @param description 수단 등록 설명(선택)
 * @param automaticPaymentMethods 자동 결제수단 활성화 옵션(선택)
 * @param paymentMethodTypes 허용 결제수단 타입 목록(예: {@code ["card"]}, 선택)
 * @param cardOptions 카드 3D Secure 요청 옵션(선택)
 * @param metadata 원장 추적용 키-값 메타데이터(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripeSetupIntentCreateRequest(
        String customer,
        String paymentMethod,
        Boolean confirm,
        String usage,
        String returnUrl,
        String description,
        StripeAutomaticPaymentMethodsOption automaticPaymentMethods,
        List<String> paymentMethodTypes,
        StripeCardPaymentMethodOption cardOptions,
        Map<String, String> metadata
) {

    /**
     * 컬렉션 필드를 방어적으로 불변 복사합니다.
     */
    public StripeSetupIntentCreateRequest {
        paymentMethodTypes = (paymentMethodTypes != null) ? List.copyOf(paymentMethodTypes) : null;
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }

    /**
     * 고객의 향후 오프세션 정기 과금용 결제수단을 수집하기 위한 SetupIntent 생성 요청을 조립합니다.
     *
     * @param customer 스트라이프 고객 식별자({@code cus_...})
     * @param metadata 메타데이터(선택)
     * @return 오프세션 SetupIntent 생성 요청
     */
    public static StripeSetupIntentCreateRequest forOffSessionCustomer(
            String customer,
            Map<String, String> metadata
    ) {
        return new StripeSetupIntentCreateRequest(
                customer,
                null,
                null,
                "off_session",
                null,
                null,
                StripeAutomaticPaymentMethodsOption.ofEnabled(),
                null,
                null,
                metadata
        );
    }

    /**
     * 이미 수집된 {@code PaymentMethod}를 고객에게 연결하며 즉시 인증 확정({@code confirm=true})하는
     * SetupIntent 요청을 조립합니다.
     *
     * @param customer 스트라이프 고객 식별자({@code cus_...})
     * @param paymentMethod 등록할 {@code pm_...} 식별자
     * @param returnUrl 3DS 인증 복귀 URL(선택)
     * @param metadata 메타데이터(선택)
     * @return 즉시 확정 SetupIntent 생성 요청
     */
    public static StripeSetupIntentCreateRequest confirmForCustomer(
            String customer,
            String paymentMethod,
            String returnUrl,
            Map<String, String> metadata
    ) {
        return new StripeSetupIntentCreateRequest(
                customer,
                paymentMethod,
                Boolean.TRUE,
                "off_session",
                returnUrl,
                null,
                null,
                List.of("card"),
                null,
                metadata
        );
    }
}
