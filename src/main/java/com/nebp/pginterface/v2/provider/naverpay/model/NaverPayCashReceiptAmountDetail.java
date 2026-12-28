package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 현금영수증 금액 조회 응답 내 개별 결제건의 현금영수증 발행 대상 금액 상세
 * ({@code cashReceiptAmount})를 표현하는 불변 레코드입니다.
 *
 * @param primaryCashAmount 현금성 주 결제수단 중 현금영수증 발행 대상 금액
 * @param npointCashAmount 네이버페이 포인트/머니 중 현금영수증 발행 대상 금액
 * @param giftCardCashAmount 기프트카드 결제 금액 중 현금영수증 발행 대상 금액
 * @param totalCashAmount 현금영수증 발행 대상 총액
 * @param supplyCashAmount 현금성 총 공급가액
 * @param vatCashAmount 현금성 총 부가세
 * @param envDepositCashAmount 현금성 결제 금액 중 컵 보증금(발행 제외 금액)
 * @param primaryPayMeans 결제에 사용된 현금성 주 결제수단({@code BANK} 등)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayCashReceiptAmountDetail(
        Long primaryCashAmount,
        Long npointCashAmount,
        Long giftCardCashAmount,
        Long totalCashAmount,
        Long supplyCashAmount,
        Long vatCashAmount,
        Long envDepositCashAmount,
        String primaryPayMeans
) {
}
