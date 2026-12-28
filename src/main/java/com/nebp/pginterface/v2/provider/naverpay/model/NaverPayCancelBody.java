package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 결제 취소({@code v1/cancel}) 응답의 {@code body} 객체를 표현하는 불변 레코드입니다.
 *
 * @param paymentId 네이버페이 결제번호
 * @param payHistId 취소 결제 이력 번호
 * @param primaryPayMeans 취소 처리된 주 결제수단({@code CARD}, {@code BANK} 등)
 * @param primaryPayCancelAmount 주 결제수단 취소 금액
 * @param primaryPayRestAmount 취소 후 남은 주 결제수단 잔여 금액
 * @param npointCancelAmount 네이버페이 포인트/머니 취소 금액
 * @param npointRestAmount 취소 후 남은 네이버페이 포인트/머니 잔여 금액
 * @param giftCardCancelAmount 기프트카드 취소 금액
 * @param giftCardRestAmount 취소 후 남은 기프트카드 잔여 금액
 * @param discountCancelAmount 즉시 할인 취소 금액
 * @param discountRestAmount 취소 후 남은 즉시 할인 잔여 금액
 * @param taxScopeAmount 과세 취소 금액
 * @param taxExScopeAmount 면세 취소 금액
 * @param taxScopeRestAmount 취소 후 남은 과세 잔여 금액
 * @param taxExScopeRestAmount 취소 후 남은 면세 잔여 금액
 * @param environmentDepositAmount 컵 보증금 취소 금액
 * @param environmentDepositRestAmount 취소 후 남은 컵 보증금 잔여 금액
 * @param cancelYmdt 취소 일시({@code yyyyMMddHHmmss})
 * @param totalRestAmount 취소 후 남은 전체 잔여 결제 금액
 * @param applyRestAmount 취소 후 남은 구매자 결제 잔액
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayCancelBody(
        String paymentId,
        String payHistId,
        String primaryPayMeans,
        Long primaryPayCancelAmount,
        Long primaryPayRestAmount,
        Long npointCancelAmount,
        Long npointRestAmount,
        Long giftCardCancelAmount,
        Long giftCardRestAmount,
        Long discountCancelAmount,
        Long discountRestAmount,
        Long taxScopeAmount,
        Long taxExScopeAmount,
        Long taxScopeRestAmount,
        Long taxExScopeRestAmount,
        Long environmentDepositAmount,
        Long environmentDepositRestAmount,
        String cancelYmdt,
        Long totalRestAmount,
        Long applyRestAmount
) {
}
