package com.nebp.pginterface.v2.provider.worldpayaccess.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValueInfo;

/**
 * 월드페이 엑세스 부분 승인 취소({@code _actions.partiallyCancelPayment.href}) 호출 시 전송하는
 * 요청 본문 레코드입니다.
 *
 * @param value 부분 취소할 금액 및 승인 통화(필수)
 * @param reference 가맹점 부분 취소 참조 번호(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessPartialCancelRequest(
        WorldpayAccessValueInfo value,
        String reference
) {
}
