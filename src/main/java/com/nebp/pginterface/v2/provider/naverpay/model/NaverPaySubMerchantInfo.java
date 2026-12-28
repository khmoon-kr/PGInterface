package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 결제 예약·승인·조회 시 전달·반환되는 하부 가맹점 정보({@code subMerchantInfo}) 불변 레코드입니다.
 *
 * @param subMerchantName 하부 가맹점명
 * @param subMerchantId 하부 가맹점 ID
 * @param subMerchantBusinessNo 하부 가맹점 사업자등록번호(숫자 10자리, {@code toString()} 마스킹)
 * @param subMerchantPayId 하부 가맹점 결제키
 * @param subMerchantTelephoneNo 하부 가맹점 대표 전화번호({@code toString()} 마스킹)
 * @param subMerchantCustomerServiceUrl 하부 가맹점 고객 서비스 URL
 * @param subMerchantUrl 하부 가맹점 대표 페이지 URL({@code https://host})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPaySubMerchantInfo(
        String subMerchantName,
        String subMerchantId,
        String subMerchantBusinessNo,
        String subMerchantPayId,
        String subMerchantTelephoneNo,
        String subMerchantCustomerServiceUrl,
        String subMerchantUrl
) {

    /**
     * 사업자등록번호 및 대표 전화번호가 평문으로 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPaySubMerchantInfo[subMerchantName=" + subMerchantName
                + ", subMerchantId=" + subMerchantId
                + ", subMerchantBusinessNo=" + (subMerchantBusinessNo != null ? "[MASKED]" : "null")
                + ", subMerchantPayId=" + subMerchantPayId
                + ", subMerchantTelephoneNo=" + (subMerchantTelephoneNo != null ? "[MASKED]" : "null")
                + ", subMerchantCustomerServiceUrl=" + subMerchantCustomerServiceUrl
                + ", subMerchantUrl=" + subMerchantUrl + "]";
    }
}
