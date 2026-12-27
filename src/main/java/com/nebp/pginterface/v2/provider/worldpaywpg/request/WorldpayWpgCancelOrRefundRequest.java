package com.nebp.pginterface.v2.provider.worldpaywpg.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;

/**
 * 월드페이 WPG 거래의 현재 상태에 따라 승인 상태이면 취소로, 매입 완료 상태이면 환불로
 * 자동 처리하는 {@code <modify><orderModification><cancelOrRefund>} 요청 레코드입니다.
 *
 * @param merchantCode WPG 가맹점 코드(필수)
 * @param orderCode 대상 주문 고유 코드(필수)
 * @param partialAmount 부분 취소·부분 환불 금액(전액 처리 시 {@code null})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgCancelOrRefundRequest(
        String merchantCode,
        String orderCode,
        WorldpayWpgAmountInfo partialAmount
) {

    /**
     * 전액 취소 또는 환불({@code <cancelOrRefund/>}) 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 대상 주문 고유 코드
     * @return 전액 {@link WorldpayWpgCancelOrRefundRequest}
     */
    public static WorldpayWpgCancelOrRefundRequest full(String merchantCode, String orderCode) {
        return new WorldpayWpgCancelOrRefundRequest(merchantCode, orderCode, null);
    }
}
