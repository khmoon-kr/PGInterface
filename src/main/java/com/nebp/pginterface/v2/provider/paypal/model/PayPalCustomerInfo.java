package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 Vault v3 및 주문 저장 속성에서 사용하는 고객 식별 정보({@code customer})를 표현하는 불변 레코드입니다.
 *
 * @param id 페이팔이 발급한 고유 고객 ID({@code customer.id})
 * @param emailAddress 고객 이메일 주소(선택, {@code toString()} 마스킹)
 * @param merchantCustomerId 가맹점 내부 회원 고유 식별자({@code merchant_customer_id}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalCustomerInfo(
        String id,
        @JsonProperty("email_address") String emailAddress,
        @JsonProperty("merchant_customer_id") String merchantCustomerId
) {

    /**
     * 이메일 주소가 평문으로 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalCustomerInfo[id=" + id
                + ", emailAddress=" + (emailAddress != null ? "[MASKED]" : "null")
                + ", merchantCustomerId=" + merchantCustomerId + "]";
    }
}
