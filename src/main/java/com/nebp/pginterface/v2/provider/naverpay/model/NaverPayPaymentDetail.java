package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 단건 결제 승인({@code v2.2/apply/payment}) 및 자동결제 승인({@code recurrent/pay/v3/approval})
 * 응답의 {@code body.detail} 결제 상세 정보를 표현하는 불변 레코드입니다.
 *
 * @param paymentId 네이버페이 결제번호
 * @param payHistId 네이버페이 결제 이력 번호
 * @param merchantName 가맹점명
 * @param merchantId 가맹점 아이디
 * @param merchantPayKey 가맹점 주문·결제번호
 * @param merchantPayTransactionKey 가맹점 결제 트랜잭션 번호(선택)
 * @param merchantUserKey 가맹점 사용자 식별키
 * @param admissionTypeCode 결제승인 유형({@code 01}: 원결제 승인, {@code 03}: 전체취소, {@code 04}: 부분취소)
 * @param admissionYmdt 결제/취소 일시({@code yyyyMMddHHmmss})
 * @param tradeConfirmYmdt 거래 완료 일시({@code yyyyMMddHHmmss})
 * @param admissionState 결제/취소 최종 상태({@code SUCCESS}, {@code FAIL})
 * @param totalPayAmount 총 결제 금액
 * @param applyPayAmount 구매자 실결제 금액(즉시할인 제외, 단건 승인 응답 제공)
 * @param primaryPayAmount 주 결제수단 결제 금액
 * @param npointPayAmount 네이버페이 포인트/머니 결제 금액
 * @param giftCardAmount 기프트카드 결제 금액(단건 승인 필드명)
 * @param giftCardPayAmount 기프트카드 결제 금액(자동결제 승인 필드명)
 * @param discountPayAmount 즉시 할인 금액
 * @param taxScopeAmount 과세 결제 금액
 * @param taxExScopeAmount 면세 결제 금액
 * @param environmentDepositAmount 컵 보증금 결제 금액
 * @param primaryPayMeans 주 결제수단({@code CARD}, {@code BANK}, 포인트 단독 시 빈 문자열)
 * @param cardCorpCode 주 결제수단 카드사 코드
 * @param cardNo 마스킹된 카드번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param cardAuthNo 카드 승인번호
 * @param cardInstCount 할부 개월 수(일시불 {@code 0})
 * @param usedCardPoint 카드사 포인트 사용 여부
 * @param bankCorpCode 주 결제수단 은행 코드
 * @param bankAccountNo 마스킹된 계좌번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param productName 상품명
 * @param settleExpected 정산 예정 금액 계산 완료 여부
 * @param settleExpectAmount 정산 예정 금액
 * @param payCommissionAmount 결제 수수료 금액
 * @param merchantExtraParameter 가맹점 예비 파라미터
 * @param userIdentifier 암호화된 사용자 구분값({@code toString()}에서 {@code [MASKED]} 처리)
 * @param subMerchantInfo 하부 가맹점 정보(선택)
 * @param extraDeduction 도서·공연·영화 문화비 소득공제 여부
 * @param useCfmYmdt 이용 완료일({@code yyyyMMdd})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayPaymentDetail(
        String paymentId,
        String payHistId,
        String merchantName,
        String merchantId,
        String merchantPayKey,
        String merchantPayTransactionKey,
        String merchantUserKey,
        String admissionTypeCode,
        String admissionYmdt,
        String tradeConfirmYmdt,
        String admissionState,
        Long totalPayAmount,
        Long applyPayAmount,
        Long primaryPayAmount,
        Long npointPayAmount,
        Long giftCardAmount,
        Long giftCardPayAmount,
        Long discountPayAmount,
        Long taxScopeAmount,
        Long taxExScopeAmount,
        Long environmentDepositAmount,
        String primaryPayMeans,
        String cardCorpCode,
        String cardNo,
        String cardAuthNo,
        Integer cardInstCount,
        Boolean usedCardPoint,
        String bankCorpCode,
        String bankAccountNo,
        String productName,
        Boolean settleExpected,
        Long settleExpectAmount,
        Long payCommissionAmount,
        String merchantExtraParameter,
        String userIdentifier,
        NaverPaySubMerchantInfo subMerchantInfo,
        Boolean extraDeduction,
        String useCfmYmdt
) {

    /**
     * 카드번호, 계좌번호 및 암호화된 사용자 구분값을 {@code [MASKED]}로 치환해 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayPaymentDetail[paymentId=" + paymentId
                + ", payHistId=" + payHistId
                + ", merchantPayKey=" + merchantPayKey
                + ", admissionState=" + admissionState
                + ", totalPayAmount=" + totalPayAmount
                + ", primaryPayMeans=" + primaryPayMeans
                + ", cardNo=" + (cardNo != null ? "[MASKED]" : "null")
                + ", bankAccountNo=" + (bankAccountNo != null ? "[MASKED]" : "null")
                + ", userIdentifier=" + (userIdentifier != null ? "[MASKED]" : "null") + "]";
    }
}
