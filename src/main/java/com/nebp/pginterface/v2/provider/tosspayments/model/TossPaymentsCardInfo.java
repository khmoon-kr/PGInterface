package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 결제·빌링키 응답 내 카드 결제수단 상세 정보를 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param issuerCode 카드 발급사 코드
 * @param acquirerCode 카드 매입사 코드
 * @param number 마스킹된 카드 번호
 * @param installmentPlanMonths 할부 개월 수(일시불은 0)
 * @param approveNo 카드사 승인 번호
 * @param cardType 카드 종류(신용, 체크 등)
 * @param ownerType 카드 소유자 구분(개인, 법인)
 * @param amount 카드 결제 금액
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsCardInfo(
        String issuerCode,
        String acquirerCode,
        String number,
        Integer installmentPlanMonths,
        String approveNo,
        String cardType,
        String ownerType,
        Long amount
) {
}
