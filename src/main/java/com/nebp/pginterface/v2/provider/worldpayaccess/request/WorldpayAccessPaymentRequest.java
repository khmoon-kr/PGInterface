package com.nebp.pginterface.v2.provider.worldpayaccess.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessInstructionInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessMerchantInfo;

/**
 * 월드페이 엑세스(Worldpay Access) 결제 생성 API({@code POST /api/payments})의 최상위 요청 본문
 * 레코드입니다.
 *
 * @param transactionReference 가맹점이 생성한 거래 고유 참조 번호(1~64자, 필수)
 * @param orderReference 가맹점 주문 참조 번호(선택)
 * @param channel 결제 채널 구분(선택, 예: {@code "ecom"}, {@code "moto"})
 * @param merchant 가맹점 엔티티 및 MCC 정보(필수)
 * @param instruction 카드 결제수단, 금액, 3DS, 토큰화, 자동매입 등을 담은 결제 지시 객체(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessPaymentRequest(
        String transactionReference,
        String orderReference,
        String channel,
        WorldpayAccessMerchantInfo merchant,
        WorldpayAccessInstructionInfo instruction
) {

    /**
     * 필수 항목({@code transactionReference}, {@code merchant}, {@code instruction})만으로
     * 결제 요청 레코드를 생성합니다.
     *
     * @param transactionReference 거래 고유 참조 번호
     * @param merchant 가맹점 엔티티 정보
     * @param instruction 결제 지시 객체
     * @return 생성된 {@link WorldpayAccessPaymentRequest}
     */
    public static WorldpayAccessPaymentRequest of(
            String transactionReference,
            WorldpayAccessMerchantInfo merchant,
            WorldpayAccessInstructionInfo instruction
    ) {
        return new WorldpayAccessPaymentRequest(transactionReference, null, null, merchant, instruction);
    }
}
