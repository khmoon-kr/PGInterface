package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 주문 금액의 세부 항목별 합계 분해({@code amount.breakdown})를 표현하는 불변 레코드입니다.
 *
 * @param itemTotal 상품 단가 합계({@code item_total})
 * @param shipping 배송비({@code shipping})
 * @param handling 취급 수수료({@code handling})
 * @param taxTotal 세금 합계({@code tax_total})
 * @param discount 할인 차감 금액({@code discount})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalAmountBreakdown(
        @JsonProperty("item_total") PayPalMoneyInfo itemTotal,
        PayPalMoneyInfo shipping,
        PayPalMoneyInfo handling,
        @JsonProperty("tax_total") PayPalMoneyInfo taxTotal,
        PayPalMoneyInfo discount
) {
}
