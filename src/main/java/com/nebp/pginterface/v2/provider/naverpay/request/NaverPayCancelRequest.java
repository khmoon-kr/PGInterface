package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 단건·자동결제 공통 결제 취소({@code POST .../payments/v1/cancel}, Form-UrlEncoded) 요청 레코드입니다.
 *
 * @param paymentId 취소할 네이버페이 결제번호(필수)
 * @param merchantPayTransactionKey 가맹점 결제 트랜잭션 번호(선택)
 * @param cancelAmount 취소 요청 금액(필수, 과세 + 면세 + 컵 보증금 합계와 일치)
 * @param cancelReason 취소 사유(필수, 256바이트 이내)
 * @param cancelRequester 취소 요청자 구분(필수, {@code "1"}: 구매자, {@code "2"}: 가맹점 관리자)
 * @param taxScopeAmount 과세 취소 금액(필수)
 * @param taxExScopeAmount 면세 취소 금액(필수)
 * @param environmentDepositAmount 컵 보증금 취소 금액(선택)
 * @param doCompareRest 예상 잔여 금액 대조 수행 여부(선택, {@code 1}: 수행, {@code 0}: 미수행)
 * @param expectedRestAmount 이번 취소 수행 후 기대하는 잔여 금액({@code doCompareRest == 1}일 때 사용)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayCancelRequest(
        String paymentId,
        String merchantPayTransactionKey,
        Long cancelAmount,
        String cancelReason,
        String cancelRequester,
        Long taxScopeAmount,
        Long taxExScopeAmount,
        Long environmentDepositAmount,
        Integer doCompareRest,
        Long expectedRestAmount
) {

    /**
     * 가맹점 관리자({@code "2"}) 기준 기본 과세·면세 취소 요청을 생성합니다.
     *
     * @param paymentId 네이버페이 결제번호
     * @param cancelAmount 취소 금액
     * @param cancelReason 취소 사유
     * @param taxScopeAmount 과세 취소 금액
     * @param taxExScopeAmount 면세 취소 금액
     * @return {@link NaverPayCancelRequest} 인스턴스
     */
    public static NaverPayCancelRequest ofMerchant(
            String paymentId,
            Long cancelAmount,
            String cancelReason,
            Long taxScopeAmount,
            Long taxExScopeAmount
    ) {
        return new NaverPayCancelRequest(
                paymentId,
                null,
                cancelAmount,
                cancelReason,
                "2",
                taxScopeAmount,
                taxExScopeAmount,
                null,
                null,
                null
        );
    }
}
