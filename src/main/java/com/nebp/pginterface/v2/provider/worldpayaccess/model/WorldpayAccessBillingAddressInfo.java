package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 카드 AVS(Address Verification Service) 및 EMV 3DS 인증에 사용되는 청구지 주소 모델 레코드입니다.
 *
 * @param address1 기본 도로명·번지 주소 1행
 * @param address2 상세 주소 2행(선택)
 * @param address3 보조 주소 3행(선택)
 * @param postalCode 우편번호
 * @param city 도시명
 * @param state 주·도 코드(선택)
 * @param countryCode ISO 3166-1 alpha-2 2자리 국가 코드(예: {@code "GB"}, {@code "US"}, {@code "KR"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessBillingAddressInfo(
        String address1,
        String address2,
        String address3,
        String postalCode,
        String city,
        String state,
        String countryCode
) {
}
