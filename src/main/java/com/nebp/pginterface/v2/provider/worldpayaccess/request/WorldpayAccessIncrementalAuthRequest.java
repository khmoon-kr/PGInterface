package com.nebp.pginterface.v2.provider.worldpayaccess.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValueInfo;

/**
 * 월드페이 엑세스 증액 승인({@code _actions.increaseAuthorizedAmount.href}) 호출 시 추가로 증액할
 * 금액을 전송하는 요청 본문 레코드입니다.
 *
 * @param value 추가 증액할 금액 및 승인 통화(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessIncrementalAuthRequest(
        WorldpayAccessValueInfo value
) {
}
