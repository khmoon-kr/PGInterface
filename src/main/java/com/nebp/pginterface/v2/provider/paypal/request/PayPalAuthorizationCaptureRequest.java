package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalMoneyInfo;

/**
 * 페이팔 Payments v2 선승인 거래 매입({@code POST /v2/payments/authorizations/{authorization_id}/capture})
 * 요청 본문 레코드입니다.
 *
 * @param amount 부분·전액 매입 금액(생략 시 승인 전액 매입)
 * @param invoiceId 가맹점 외부 송장 번호({@code invoice_id}, 선택)
 * @param finalCapture 최종 매입 여부({@code true}이면 잔여 승인 한도 즉시 해제, 선택)
 * @param noteToPayer 구매자 거래 내역·이메일에 표시할 안내 메모({@code note_to_payer}, 선택)
 * @param softDescriptor 카드·계좌 명세서 표기 설명({@code soft_descriptor}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalAuthorizationCaptureRequest(
        PayPalMoneyInfo amount,
        @JsonProperty("invoice_id") String invoiceId,
        @JsonProperty("final_capture") Boolean finalCapture,
        @JsonProperty("note_to_payer") String noteToPayer,
        @JsonProperty("soft_descriptor") String softDescriptor
) {

    /**
     * 승인된 전액을 최종 매입하는 빈 요청 객체를 생성합니다.
     *
     * @return 전액 매입용 {@link PayPalAuthorizationCaptureRequest}
     */
    public static PayPalAuthorizationCaptureRequest fullCapture() {
        return new PayPalAuthorizationCaptureRequest(null, null, true, null, null);
    }
}
