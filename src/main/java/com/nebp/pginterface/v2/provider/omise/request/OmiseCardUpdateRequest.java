package com.nebp.pginterface.v2.provider.omise.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 오미세(Omise) 고객 저장 카드 메타데이터(만료일·소유자명·청구지) 수정 API
 * ({@code PATCH /customers/{id}/cards/{card_id}})의 요청 본문을 표현하는 불변 레코드입니다.
 *
 * @param expirationMonth 변경할 카드 만료 월(1~12, 선택)
 * @param expirationYear 변경할 카드 만료 연도(4자리, 선택)
 * @param name 변경할 카드 소유자명(선택)
 * @param city 변경할 청구지 도시명(선택)
 * @param postalCode 변경할 청구지 우편번호(선택)
 * @param state 변경할 청구지 주·도(선택)
 * @param street1 변경할 청구지 주소 첫째 줄(선택)
 * @param street2 변경할 청구지 주소 둘째 줄(선택)
 * @param phoneNumber 변경할 카드 소유자 전화번호(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmiseCardUpdateRequest(
        @JsonProperty("expiration_month") Integer expirationMonth,
        @JsonProperty("expiration_year") Integer expirationYear,
        String name,
        String city,
        @JsonProperty("postal_code") String postalCode,
        String state,
        String street1,
        String street2,
        @JsonProperty("phone_number") String phoneNumber
) {
}
