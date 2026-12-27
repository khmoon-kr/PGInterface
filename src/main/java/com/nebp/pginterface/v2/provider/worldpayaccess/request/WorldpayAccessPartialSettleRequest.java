package com.nebp.pginterface.v2.provider.worldpayaccess.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessSequenceInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValueInfo;

/**
 * 월드페이 엑세스 부분 매입({@code _actions.partiallySettlePayment.href}) 호출 시 전송하는
 * 요청 본문 레코드입니다.
 *
 * @param value 부분 매입할 금액 및 승인 통화(필수)
 * @param reference 가맹점 부분 매입 참조 번호(필수)
 * @param sequence 전체 부분 매입 중 현재 순번 정보(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessPartialSettleRequest(
        WorldpayAccessValueInfo value,
        String reference,
        WorldpayAccessSequenceInfo sequence
) {
}
