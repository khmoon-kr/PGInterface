package com.nebp.pginterface.v2.provider.worldpaywpg.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;

/**
 * 월드페이 WPG 주문 변경({@code capture}, {@code cancel}, {@code refund}, {@code cancelOrRefund})
 * 요청 수락 응답({@code <reply><ok>...</ok></reply>})을 표현하는 최상위 응답 레코드입니다.
 *
 * @param merchantCode 응답 {@code <paymentService merchantCode="...">}의 가맹점 코드
 * @param orderCode 변경 요청이 접수된 주문 고유 코드
 * @param receivedType 접수 확인 XML 요소명(예: {@code "captureReceived"}, {@code "cancelReceived"}, {@code "refundReceived"}, {@code "voidReceived"})
 * @param amount 접수 응답에 포함된 금액 정보({@code cancelReceived}·{@code voidReceived} 등 금액 미포함 시 {@code null})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayWpgModificationResponse(
        String merchantCode,
        String orderCode,
        String receivedType,
        WorldpayWpgAmountInfo amount
) {
}
