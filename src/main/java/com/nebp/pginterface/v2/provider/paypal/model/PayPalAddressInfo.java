package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 청구지·배송지 국제 우편 주소({@code address})를 표현하는 불변 레코드입니다.
 *
 * @param addressLine1 기본 주소 1({@code address_line_1}, 선택)
 * @param addressLine2 상세 주소 2({@code address_line_2}, 선택)
 * @param adminArea2 시·군·구({@code admin_area_2}, 선택)
 * @param adminArea1 주·도({@code admin_area_1}, 선택)
 * @param postalCode 우편번호({@code postal_code}, 선택)
 * @param countryCode 2자리 ISO-3166-1 국가 코드({@code country_code}, 필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalAddressInfo(
        @JsonProperty("address_line_1") String addressLine1,
        @JsonProperty("address_line_2") String addressLine2,
        @JsonProperty("admin_area_2") String adminArea2,
        @JsonProperty("admin_area_1") String adminArea1,
        @JsonProperty("postal_code") String postalCode,
        @JsonProperty("country_code") String countryCode
) {
}
