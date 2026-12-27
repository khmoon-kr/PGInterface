package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG {@code <shopper>} 요소(이메일, 구매자 범위 토큰용 인증 구매자 ID, 브라우저 환경 정보)를
 * 표현하는 모델 레코드입니다.
 *
 * @param shopperEmailAddress 구매자 이메일 주소(선택)
 * @param authenticatedShopperId 구매자 토큰({@code tokenScope="shopper"}) 발급·사용 시 필수인 고유 구매자 식별자(선택)
 * @param browser 구매자 브라우저 환경 정보(3DS 연동 시 권장, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgShopperInfo(
        String shopperEmailAddress,
        String authenticatedShopperId,
        WorldpayWpgBrowserInfo browser
) {
}
