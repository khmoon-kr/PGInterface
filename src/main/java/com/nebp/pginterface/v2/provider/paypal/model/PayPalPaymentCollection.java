package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * 주문 구매 단위의 승인·매입·환불 내역 컬렉션({@code purchase_units[].payments})을 표현하는 불변 레코드입니다.
 *
 * @param authorizations 승인(Authorization) 트랜잭션 목록(선택)
 * @param captures 매입(Capture) 트랜잭션 목록(선택)
 * @param refunds 환불(Refund) 트랜잭션 목록(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalPaymentCollection(
        List<PayPalTransactionDetail> authorizations,
        List<PayPalTransactionDetail> captures,
        List<PayPalTransactionDetail> refunds
) {

    /**
     * 승인·매입·환불 리스트를 각각 불변 리스트로 방어적 복사합니다.
     */
    public PayPalPaymentCollection {
        authorizations = (authorizations != null) ? List.copyOf(authorizations) : null;
        captures = (captures != null) ? List.copyOf(captures) : null;
        refunds = (refunds != null) ? List.copyOf(refunds) : null;
    }
}
