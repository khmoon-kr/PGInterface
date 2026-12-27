package com.nebp.pginterface.v2.provider.worldpayaccess.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스 전액 승인 취소({@code _actions.cancelPayment.href}) 호출 시 선택적 취소 참조 번호를
 * 전달하기 위한 요청 본문 레코드입니다.
 *
 * @param reference 가맹점이 부여하는 취소 참조 번호(1~128자 영숫자·하이픈, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessCancelRequest(
        String reference
) {
}
