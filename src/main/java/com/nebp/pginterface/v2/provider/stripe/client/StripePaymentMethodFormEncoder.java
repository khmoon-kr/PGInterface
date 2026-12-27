package com.nebp.pginterface.v2.provider.stripe.client;

import com.nebp.pginterface.v2.provider.stripe.request.StripeCustomerCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentMethodAttachRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeSetupIntentCreateRequest;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * {@link StripePaymentMethodClient}의 불변 요청 {@code record}를 스트라이프 공식
 * {@code application/x-www-form-urlencoded} 브래킷 파라미터 맵으로 변환하는 내부 인코더입니다.
 */
final class StripePaymentMethodFormEncoder {

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private StripePaymentMethodFormEncoder() {
    }

    /**
     * {@link StripeSetupIntentCreateRequest}를 {@code POST /v1/setup_intents} 폼 파라미터로 변환합니다.
     *
     * @param request SetupIntent 생성 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeSetupIntentCreate(StripeSetupIntentCreateRequest request) {
        return new StripeFormParams()
                .putString("customer", request.customer())
                .putString("payment_method", request.paymentMethod())
                .putBoolean("confirm", request.confirm())
                .putString("usage", request.usage())
                .putString("return_url", request.returnUrl())
                .putString("description", request.description())
                .putAutomaticPaymentMethods(request.automaticPaymentMethods())
                .putIndexedList("payment_method_types", request.paymentMethodTypes())
                .putCardOptions(request.cardOptions())
                .putMetadata(request.metadata())
                .build();
    }

    /**
     * {@link StripeCustomerCreateRequest}를 {@code POST /v1/customers} 폼 파라미터로 변환합니다.
     *
     * @param request 고객 생성 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeCustomerCreate(StripeCustomerCreateRequest request) {
        return new StripeFormParams()
                .putString("email", request.email())
                .putString("name", request.name())
                .putString("phone", request.phone())
                .putString("description", request.description())
                .putString("payment_method", request.paymentMethod())
                .putString("invoice_settings[default_payment_method]", request.defaultPaymentMethod())
                .putAddress("address", request.address())
                .putMetadata(request.metadata())
                .build();
    }

    /**
     * {@link StripePaymentMethodAttachRequest}를 {@code POST /v1/payment_methods/{id}/attach} 폼 파라미터로 변환합니다.
     *
     * @param request 결제수단 연결 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeAttach(StripePaymentMethodAttachRequest request) {
        return new StripeFormParams()
                .putString("customer", request.customer())
                .build();
    }

    /**
     * 본문 파라미터가 없는 {@code POST} 엔드포인트(예: {@code detach})에 전달할 빈 폼 맵을 반환합니다.
     *
     * @return 비어 있는 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> emptyForm() {
        return new LinkedMultiValueMap<>();
    }
}
