package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 결제 내역 조회({@code v2.3/list/history}) 항목 내부의 참고용 정산 요약({@code settleInfo})
 * 불변 레코드입니다.
 *
 * @param settleCreated 정산 데이터 계산 완료 여부({@code false}이면 미완료)
 * @param totalSettleAmount 전체 정산 입금 금액
 * @param totalCommissionAmount 전체 네이버페이 정산 수수료 금액
 * @param primarySettleAmount 주 결제수단 정산 입금 금액
 * @param primaryCommissionAmount 주 결제수단 정산 수수료 금액
 * @param npointSettleAmount 네이버페이 포인트/머니 정산 입금 금액
 * @param npointCommissionAmount 네이버페이 포인트/머니 정산 수수료 금액
 * @param giftCardSettleAmount 기프트카드 정산 입금 금액
 * @param giftCardCommissionAmount 기프트카드 정산 수수료 금액
 * @param discountSettleAmount 즉시 할인 정산 입금 금액
 * @param discountCommissionAmount 즉시 할인 정산 수수료 금액
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPaySettleInfo(
        Boolean settleCreated,
        Long totalSettleAmount,
        Long totalCommissionAmount,
        Long primarySettleAmount,
        Long primaryCommissionAmount,
        Long npointSettleAmount,
        Long npointCommissionAmount,
        Long giftCardSettleAmount,
        Long giftCardCommissionAmount,
        Long discountSettleAmount,
        Long discountCommissionAmount
) {
}
