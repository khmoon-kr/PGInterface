package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 결제({@code Payment.card}) 및 빌링키({@code Billing.card}) 응답 내 카드 결제수단 상세 정보를
 * 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param issuerCode 카드 발급사 두 자리 코드
 * @param acquirerCode 카드 매입사 두 자리 코드
 * @param number 마스킹된 카드 번호
 * @param installmentPlanMonths 할부 개월 수(일시불은 {@code 0})
 * @param isInterestFree 무이자 할부 적용 여부
 * @param interestPayer 할부 수수료 부담 주체({@code BUYER}, {@code CARD_COMPANY}, {@code MERCHANT})
 * @param approveNo 카드사 승인 번호
 * @param useCardPoint 카드사 포인트 사용 여부
 * @param cardType 카드 종류({@code 신용}, {@code 체크}, {@code 기프트}, {@code 미확인})
 * @param ownerType 카드 소유자 구분({@code 개인}, {@code 법인}, {@code 미확인})
 * @param acquireStatus 카드 매입 상태({@code READY}, {@code REQUESTED}, {@code COMPLETED}, {@code CANCEL_REQUESTED}, {@code CANCELED})
 * @param amount 카드사에 결제 요청한 금액(즉시 할인 금액 포함)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsCardInfo(
        String issuerCode,
        String acquirerCode,
        String number,
        Integer installmentPlanMonths,
        Boolean isInterestFree,
        String interestPayer,
        String approveNo,
        Boolean useCardPoint,
        String cardType,
        String ownerType,
        String acquireStatus,
        Long amount
) {
}
