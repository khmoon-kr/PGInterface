package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayCancelBody;

/**
 * 네이버페이 단건·자동결제 공통 결제 취소({@code POST .../payments/v1/cancel}) 응답 레코드입니다.
 *
 * <p>네이버페이 공식 가이드에 따라 {@code code}가 {@code Success}뿐 아니라 원천사 비동기 재시도 예정 상태인
 * {@code CancelNotComplete}인 경우에도 정상 취소 접수 본문({@code body})이 함께 반환됩니다.
 *
 * @param code 결과 코드({@code Success} 또는 {@code CancelNotComplete})
 * @param message 응답 메시지
 * @param body 취소 금액 및 잔여 금액 상세를 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayCancelResponse(
        String code,
        String message,
        NaverPayCancelBody body
) {

    /**
     * 취소가 즉시 완료({@code Success})되었는지 확인합니다.
     *
     * @return {@code code}가 {@code Success}이면 {@code true}
     */
    public boolean isSuccess() {
        return "Success".equalsIgnoreCase(code);
    }

    /**
     * 네이버페이 자동 취소 재처리 예정 상태({@code CancelNotComplete})인지 확인합니다.
     *
     * @return {@code code}가 {@code CancelNotComplete}이면 {@code true}
     */
    public boolean isCancelNotComplete() {
        return "CancelNotComplete".equalsIgnoreCase(code);
    }
}
