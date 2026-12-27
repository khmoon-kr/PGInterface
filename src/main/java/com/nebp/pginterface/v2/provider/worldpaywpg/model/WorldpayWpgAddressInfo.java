package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG 카드 청구지 주소({@code <cardAddress><address>...</address></cardAddress>})를
 * 표현하는 모델 레코드입니다.
 *
 * @param firstName 수취인·소유자 이름(선택)
 * @param lastName 수취인·소유자 성(선택)
 * @param address1 주소 1행
 * @param address2 주소 2행(선택)
 * @param address3 주소 3행(선택)
 * @param postalCode 우편번호(AVS·3DS 필수 권장)
 * @param city 도시명
 * @param state 주·도 코드(US/CN 등 해당 국가인 경우 2자리 코드, 선택)
 * @param countryCode ISO 3166-1 alpha-2 대문자 2자리 국가 코드(예: {@code "GB"}, {@code "KR"})
 * @param telephoneNumber 연락처 전화번호(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgAddressInfo(
        String firstName,
        String lastName,
        String address1,
        String address2,
        String address3,
        String postalCode,
        String city,
        String state,
        String countryCode,
        String telephoneNumber
) {
}
