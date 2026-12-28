package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 결제 내역 조회({@code v2.3/list/history}) 응답의 개별 결제·취소 이력 항목({@code body.list[]})을
 * 표현하는 불변 레코드입니다.
 *
 * @param paymentId 네이버페이 결제번호
 * @param payHistId 네이버페이 결제 이력 번호
 * @param admissionState 결제/취소 최종 상태({@code SUCCESS}, {@code FAIL})
 * @param admissionTypeCode 결제승인 유형({@code 01}: 승인, {@code 03}: 전체취소, {@code 04}: 부분취소)
 * @param admissionYmdt 결제/취소 일시({@code yyyyMMddHHmmss})
 * @param tradeConfirmYmdt 거래 완료 일시({@code yyyyMMddHHmmss})
 * @param totalPayAmount 총 결제/취소 금액
 * @param applyPayAmount 구매자 결제/취소 금액
 * @param merchantPayTransactionKey 가맹점 결제 트랜잭션 번호(선택)
 * @param primaryPayAmount 주 결제수단 결제/취소 금액
 * @param npointPayAmount 네이버페이 포인트/머니 결제/취소 금액
 * @param giftCardPayAmount 기프트카드 결제/취소 금액
 * @param discountPayAmount 즉시 할인 결제/취소 금액
 * @param taxScopeAmount 과세 결제/취소 금액
 * @param taxExScopeAmount 면세 결제/취소 금액
 * @param environmentDepositAmount 컵 보증금 결제/취소 금액
 * @param merchantName 가맹점명
 * @param merchantId 가맹점 아이디
 * @param masterMerchantName 그룹 마스터 가맹점명
 * @param masterMerchantId 그룹 마스터 가맹점 아이디
 * @param merchantPayKey 가맹점 주문·결제번호
 * @param merchantUserKey 가맹점 사용자 키
 * @param primaryPayMeans 주 결제수단({@code CARD}, {@code BANK} 등)
 * @param cardCorpCode 주 결제수단 카드사 코드
 * @param cardNo 마스킹된 카드번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param cardAuthNo 카드 승인번호
 * @param cardInstCount 할부 개월 수
 * @param usedCardPoint 카드사 포인트 사용 유무
 * @param bankCorpCode 주 결제수단 은행 코드
 * @param bankAccountNo 마스킹된 계좌번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param productName 상품명
 * @param settleInfo 참고용 정산 요약 정보
 * @param merchantExtraParameter 가맹점 예비 필드
 * @param extraDeduction 도서·공연·영화 문화비 소득공제 여부
 * @param useCfmYmdt 이용 완료일({@code yyyyMMdd})
 * @param subMerchantInfo 하부 가맹점 정보(선택)
 * @param cancelRequester 취소 요청자 구분({@code 1}: 구매자, {@code 2}: 가맹점 관리자, {@code 3}: 네이버페이 관리자, {@code 4}: 네이버페이센터)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayHistoryItem(
        String paymentId,
        String payHistId,
        String admissionState,
        String admissionTypeCode,
        String admissionYmdt,
        String tradeConfirmYmdt,
        Long totalPayAmount,
        Long applyPayAmount,
        String merchantPayTransactionKey,
        Long primaryPayAmount,
        Long npointPayAmount,
        Long giftCardPayAmount,
        Long discountPayAmount,
        Long taxScopeAmount,
        Long taxExScopeAmount,
        Long environmentDepositAmount,
        String merchantName,
        String merchantId,
        String masterMerchantName,
        String masterMerchantId,
        String merchantPayKey,
        String merchantUserKey,
        String primaryPayMeans,
        String cardCorpCode,
        String cardNo,
        String cardAuthNo,
        Integer cardInstCount,
        Boolean usedCardPoint,
        String bankCorpCode,
        String bankAccountNo,
        String productName,
        NaverPaySettleInfo settleInfo,
        String merchantExtraParameter,
        Boolean extraDeduction,
        String useCfmYmdt,
        NaverPaySubMerchantInfo subMerchantInfo,
        String cancelRequester
) {

    /**
     * 카드번호 및 계좌번호가 로그에 노출되지 않도록 {@code [MASKED]}로 치환한 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayHistoryItem[paymentId=" + paymentId
                + ", payHistId=" + payHistId
                + ", admissionState=" + admissionState
                + ", admissionTypeCode=" + admissionTypeCode
                + ", totalPayAmount=" + totalPayAmount
                + ", merchantPayKey=" + merchantPayKey
                + ", cardNo=" + (cardNo != null ? "[MASKED]" : "null")
                + ", bankAccountNo=" + (bankAccountNo != null ? "[MASKED]" : "null") + "]";
    }
}
