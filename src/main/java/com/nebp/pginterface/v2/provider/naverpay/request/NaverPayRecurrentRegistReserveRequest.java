package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 자동결제 등록 예약({@code POST .../payments/recurrent/regist/v1/reserve}, Form-UrlEncoded)
 * 요청 레코드입니다.
 *
 * @param productCode 사용자별 중복 등록 방지용 자동결제 상품 코드(필수)
 * @param productName 대표 상품·서비스명(필수)
 * @param productCount 상품 수량(선택)
 * @param totalPayAmount 첫 회차 결제 예상 금액(필수, 프로모션·금액 미정 시 {@code 0} 허용)
 * @param returnUrl 자동결제 등록 완료 후 이동할 URL(필수)
 * @param merchantUserId 개인 식별 불가 가맹점 사용자 식별키(필수)
 * @param purchaserName 구매자 성명(위험·보험 업종 필수, {@code toString()}에서 마스킹)
 * @param purchaserBirthday 구매자 생년월일({@code yyyyMMdd}, {@code toString()}에서 마스킹)
 * @param subMerchantName 하부 가맹점명(선택)
 * @param subMerchantId 하부 가맹점 ID(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayRecurrentRegistReserveRequest(
        String productCode,
        String productName,
        Integer productCount,
        Long totalPayAmount,
        String returnUrl,
        String merchantUserId,
        String purchaserName,
        String purchaserBirthday,
        String subMerchantName,
        String subMerchantId
) {

    /**
     * 구매자 성명 및 생년월일이 평문으로 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentRegistReserveRequest[productCode=" + productCode
                + ", productName=" + productName
                + ", totalPayAmount=" + totalPayAmount
                + ", merchantUserId=" + merchantUserId
                + ", purchaserName=" + (purchaserName != null ? "[MASKED]" : "null")
                + ", purchaserBirthday=" + (purchaserBirthday != null ? "[MASKED]" : "null") + "]";
    }
}
