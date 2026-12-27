package com.nebp.pginterface.v2.provider.worldpaywpg.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;

/**
 * 월드페이 WPG 매입 완료({@code CAPTURED}) 거래의 환불
 * ({@code <modify><orderModification><refund>})을 요청하는 레코드입니다.
 *
 * @param merchantCode WPG 가맹점 코드(필수)
 * @param orderCode 환불할 주문 고유 코드(필수)
 * @param amount 환불 금액 정보(필수)
 * @param reference 가맹점 환불 추적 참조 번호(최대 128자, 선택)
 * @param fastRefund Visa/Mastercard 빠른 환불({@code fastRefund="true"}) 요청 여부(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgRefundRequest(
        String merchantCode,
        String orderCode,
        WorldpayWpgAmountInfo amount,
        String reference,
        Boolean fastRefund
) {

    /**
     * 기본 환불 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 환불할 주문 고유 코드
     * @param amount 환불 금액 정보
     * @param reference 환불 추적 참조 번호(선택)
     * @return 생성된 {@link WorldpayWpgRefundRequest}
     */
    public static WorldpayWpgRefundRequest of(
            String merchantCode,
            String orderCode,
            WorldpayWpgAmountInfo amount,
            String reference
    ) {
        return new WorldpayWpgRefundRequest(merchantCode, orderCode, amount, reference, null);
    }
}
