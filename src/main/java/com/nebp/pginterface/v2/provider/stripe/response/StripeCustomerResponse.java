package com.nebp.pginterface.v2.provider.stripe.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.stripe.model.StripeAddressInfo;
import com.nebp.pginterface.v2.provider.stripe.model.StripeInvoiceSettingsInfo;
import java.util.Map;

/**
 * 스트라이프 {@code Customer} 생성·조회 API의 JSON 응답 레코드입니다.
 *
 * @param id 고객 고유 식별자({@code cus_...})
 * @param object 리소스 타입({@code customer})
 * @param email 고객 이메일 주소
 * @param name 고객 성명 또는 상호
 * @param phone 고객 전화번호
 * @param description 고객 설명 문자열
 * @param address 고객 청구지 주소
 * @param invoiceSettings 기본 결제수단({@code default_payment_method}) 등을 포함한 인보이스 설정
 * @param created 생성 시각(Unix epoch 초)
 * @param livemode 라이브 운영 환경 여부
 * @param deleted 삭제된 고객 여부(삭제된 고객 단건 조회 시 {@code true})
 * @param metadata 키-값 메타데이터 맵
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeCustomerResponse(
        String id,
        String object,
        String email,
        String name,
        String phone,
        String description,
        StripeAddressInfo address,
        @JsonProperty("invoice_settings") StripeInvoiceSettingsInfo invoiceSettings,
        Long created,
        Boolean livemode,
        Boolean deleted,
        Map<String, String> metadata
) {

    /**
     * 메타데이터 맵을 불변 사본으로 방어적 복사합니다.
     */
    public StripeCustomerResponse {
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }
}
