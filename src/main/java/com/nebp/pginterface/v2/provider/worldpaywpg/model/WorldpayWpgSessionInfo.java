package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG {@code <paymentDetails>} 하위의 구매자 세션 정보
 * ({@code <session shopperIPAddress="..." id="..."/>})를 표현하는 모델 레코드입니다.
 *
 * <p>3DS Challenge 발생 시 2차 완료 요청({@code completeThreeDs})에서도 최초 요청과 동일한
 * {@code id}를 전달해야 합니다.
 *
 * @param shopperIpAddress 구매자 접속 IP 주소(선택)
 * @param id 가맹점이 부여한 결제 세션 고유 식별자(3DS 연동 시 필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgSessionInfo(
        String shopperIpAddress,
        String id
) {
}
