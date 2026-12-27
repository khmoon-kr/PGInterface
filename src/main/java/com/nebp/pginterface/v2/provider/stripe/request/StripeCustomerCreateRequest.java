package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.stripe.model.StripeAddressInfo;
import java.util.Map;

/**
 * 스트라이프 {@code POST /v1/customers} 빌링 고객 생성 요청 본문 레코드입니다.
 *
 * @param email 고객 이메일 주소(선택)
 * @param name 고객 성명 또는 상호(선택)
 * @param phone 고객 전화번호(선택)
 * @param description 고객 설명 문자열(선택)
 * @param paymentMethod 생성 시 고객에게 즉시 연결할 {@code PaymentMethod} 식별자({@code pm_...}, 선택)
 * @param defaultPaymentMethod {@code invoice_settings[default_payment_method]}로 지정할 기본 결제수단 식별자(선택)
 * @param address 고객 청구지 주소(선택)
 * @param metadata 가맹점 회원 식별자 등을 매핑할 키-값 메타데이터(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripeCustomerCreateRequest(
        String email,
        String name,
        String phone,
        String description,
        String paymentMethod,
        String defaultPaymentMethod,
        StripeAddressInfo address,
        Map<String, String> metadata
) {

    /**
     * 메타데이터 맵을 불변 사본으로 방어적 복사합니다.
     */
    public StripeCustomerCreateRequest {
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }

    /**
     * 기본 회원 프로필과 메타데이터로 고객 생성 요청을 조립합니다.
     *
     * @param email 고객 이메일(선택)
     * @param name 고객 이름(선택)
     * @param description 고객 설명(선택)
     * @param metadata 회원 매핑 메타데이터(선택)
     * @return 고객 생성 요청 인스턴스
     */
    public static StripeCustomerCreateRequest of(
            String email,
            String name,
            String description,
            Map<String, String> metadata
    ) {
        return new StripeCustomerCreateRequest(email, name, null, description, null, null, null, metadata);
    }
}
