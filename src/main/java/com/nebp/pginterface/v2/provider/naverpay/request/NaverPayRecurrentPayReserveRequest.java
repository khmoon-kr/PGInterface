package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 자동결제 과금 예약({@code POST .../payments/recurrent/pay/v3/reserve}, Form-UrlEncoded)
 * 요청 레코드입니다.
 *
 * @param recurrentId 과금할 자동결제 등록번호(필수, {@code toString()}에서 마스킹)
 * @param totalPayAmount 총 결제 금액(최소 10원, 필수)
 * @param taxScopeAmount 과세 대상 금액(필수)
 * @param taxExScopeAmount 면세 대상 금액(필수)
 * @param productName 상품명(필수)
 * @param productCount 상품 수량(선택)
 * @param merchantPayId 가맹점 주문·결제번호(필수)
 * @param merchantPayTransactionKey 가맹점 결제 트랜잭션 번호(선택)
 * @param merchantUserId 개인 식별 불가 가맹점 사용자 식별키(필수)
 * @param merchantExtraParameter 가맹점 예비 파라미터(선택)
 * @param useCfmYmdt 이용 완료일({@code yyyyMMdd}, 선택)
 * @param subMerchantName 하부 가맹점명(선택)
 * @param subMerchantId 하부 가맹점 ID(선택)
 * @param subMerchantBusinessNo 하부 가맹점 사업자등록번호(선택, {@code toString()}에서 마스킹)
 * @param subMerchantPayId 하부 가맹점 결제키(선택)
 * @param subMerchantTelephoneNo 하부 가맹점 대표 전화번호(선택, {@code toString()}에서 마스킹)
 * @param subMerchantCustomerServiceUrl 하부 가맹점 고객 서비스 URL(선택)
 * @param subMerchantUrl 하부 가맹점 대표 페이지 URL(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayRecurrentPayReserveRequest(
        String recurrentId,
        Long totalPayAmount,
        Long taxScopeAmount,
        Long taxExScopeAmount,
        String productName,
        Integer productCount,
        String merchantPayId,
        String merchantPayTransactionKey,
        String merchantUserId,
        String merchantExtraParameter,
        String useCfmYmdt,
        String subMerchantName,
        String subMerchantId,
        String subMerchantBusinessNo,
        String subMerchantPayId,
        String subMerchantTelephoneNo,
        String subMerchantCustomerServiceUrl,
        String subMerchantUrl
) {

    /**
     * 자동결제 등록번호 및 하부 가맹점 민감 필드가 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentPayReserveRequest[recurrentId="
                + (recurrentId != null ? "[MASKED]" : "null")
                + ", merchantPayId=" + merchantPayId
                + ", totalPayAmount=" + totalPayAmount
                + ", productName=" + productName
                + ", subMerchantBusinessNo=" + (subMerchantBusinessNo != null ? "[MASKED]" : "null")
                + ", subMerchantTelephoneNo=" + (subMerchantTelephoneNo != null ? "[MASKED]" : "null") + "]";
    }
}
