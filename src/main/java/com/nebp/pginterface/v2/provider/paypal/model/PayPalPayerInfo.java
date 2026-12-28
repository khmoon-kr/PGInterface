package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 주문 응답의 구매자 정보({@code payer})를 표현하는 불변 레코드입니다.
 *
 * @param payerId 페이팔 구매자 계정 ID({@code payer_id})
 * @param emailAddress 구매자 이메일 주소({@code email_address}, {@code toString()} 마스킹)
 * @param name 구매자 성명(선택)
 * @param address 구매자 주소(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalPayerInfo(
        @JsonProperty("payer_id") String payerId,
        @JsonProperty("email_address") String emailAddress,
        PayPalNameInfo name,
        PayPalAddressInfo address
) {

    /**
     * 구매자 이메일 주소가 평문으로 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalPayerInfo[payerId=" + payerId
                + ", emailAddress=" + (emailAddress != null ? "[MASKED]" : "null") + "]";
    }
}
