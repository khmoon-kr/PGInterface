package com.nebp.pginterface.v2.provider.worldpaywpg.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;

/**
 * 월드페이 WPG 매입 전 승인({@code AUTHORISED}) 거래의 전액 또는 부분 승인 취소
 * ({@code <modify><orderModification><cancel>})를 요청하는 레코드입니다.
 *
 * @param merchantCode WPG 가맹점 코드(필수)
 * @param orderCode 취소할 주문 고유 코드(필수)
 * @param partialAmount 부분 승인 취소 시 취소 금액(전액 승인 취소 시 {@code null})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgCancelRequest(
        String merchantCode,
        String orderCode,
        WorldpayWpgAmountInfo partialAmount
) {

    /**
     * 전액 승인 취소({@code <cancel/>}) 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 취소할 주문 고유 코드
     * @return 전액 승인 취소 요청 레코드
     */
    public static WorldpayWpgCancelRequest full(String merchantCode, String orderCode) {
        return new WorldpayWpgCancelRequest(merchantCode, orderCode, null);
    }
}
