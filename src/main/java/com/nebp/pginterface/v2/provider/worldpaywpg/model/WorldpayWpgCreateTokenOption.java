package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 결제 승인과 동시에 WPG 저장 토큰 생성을 지시하는 {@code <createToken tokenScope="...">}
 * 모델 레코드입니다.
 *
 * @param tokenScope 토큰 범위({@code "shopper"} 또는 {@code "merchant"}, 미지정 시 {@code "shopper"})
 * @param tokenEventReference 가맹점 토큰 생성 이벤트 추적 참조 번호(영숫자·밑줄 최대 64자, 선택)
 * @param tokenReason 토큰 생성 사유(최대 255자, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgCreateTokenOption(
        String tokenScope,
        String tokenEventReference,
        String tokenReason
) {

    /**
     * 구매자 범위({@code tokenScope="shopper"}) 토큰 발급 옵션을 생성합니다.
     *
     * @param tokenEventReference 토큰 이벤트 참조 번호(선택)
     * @param tokenReason 토큰 생성 사유(선택)
     * @return 생성된 {@link WorldpayWpgCreateTokenOption}
     */
    public static WorldpayWpgCreateTokenOption shopper(String tokenEventReference, String tokenReason) {
        return new WorldpayWpgCreateTokenOption("shopper", tokenEventReference, tokenReason);
    }

    /**
     * 가맹점 범위({@code tokenScope="merchant"}) 토큰 발급 옵션을 생성합니다.
     *
     * @param tokenEventReference 토큰 이벤트 참조 번호(선택)
     * @param tokenReason 토큰 생성 사유(선택)
     * @return 생성된 {@link WorldpayWpgCreateTokenOption}
     */
    public static WorldpayWpgCreateTokenOption merchant(String tokenEventReference, String tokenReason) {
        return new WorldpayWpgCreateTokenOption("merchant", tokenEventReference, tokenReason);
    }
}
