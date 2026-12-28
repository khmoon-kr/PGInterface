package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayProductItem;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPaySubMerchantInfo;
import java.util.List;

/**
 * 네이버페이 단건결제 예약({@code POST .../payments/v2/reserve}, JSON) 요청 본문 레코드입니다.
 *
 * @param modelVersion 결제 연동 모델 버전(기본 {@code "2"}, 선택)
 * @param merchantPayKey 가맹점 주문·결제번호(필수)
 * @param merchantPayTransactionKey 가맹점 결제 트랜잭션 번호(선택)
 * @param merchantUserKey 가맹점 사용자 식별키(선택, 위험 업종 필수)
 * @param productName 대표 상품명(필수)
 * @param productCount 전체 상품 수량(필수)
 * @param totalPayAmount 총 결제 금액(최소 10원, 필수)
 * @param taxScopeAmount 과세 대상 금액(필수)
 * @param taxExScopeAmount 면세 대상 금액(필수)
 * @param environmentDepositAmount 컵 보증금 금액(선택)
 * @param returnUrl 결제 인증 완료 후 리디렉션 받을 가맹점 URL(필수)
 * @param purchaserName 구매자 성명(위험·보험 업종 필수, {@code toString()}에서 마스킹)
 * @param purchaserBirthday 구매자 생년월일({@code yyyyMMdd}, {@code toString()}에서 마스킹)
 * @param extraDeduction 도서·공연·영화 문화비 소득공제 대상 여부(선택)
 * @param useCfmYmdt 이용 완료일({@code yyyyMMdd}, 선택)
 * @param merchantExtraParameter 가맹점 예비 파라미터(선택)
 * @param productItems 주문 상품 상세 목록(필수, FDS 탐지 활용)
 * @param subMerchantInfo 하부 가맹점 정보(PG·플랫폼 가맹점 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayReserveRequest(
        String modelVersion,
        String merchantPayKey,
        String merchantPayTransactionKey,
        String merchantUserKey,
        String productName,
        Integer productCount,
        Long totalPayAmount,
        Long taxScopeAmount,
        Long taxExScopeAmount,
        Long environmentDepositAmount,
        String returnUrl,
        String purchaserName,
        String purchaserBirthday,
        Boolean extraDeduction,
        String useCfmYmdt,
        String merchantExtraParameter,
        List<NaverPayProductItem> productItems,
        NaverPaySubMerchantInfo subMerchantInfo
) {

    /**
     * 상품 목록이 전달된 경우 불변 리스트로 방어적 복사합니다.
     */
    public NaverPayReserveRequest {
        productItems = (productItems != null) ? List.copyOf(productItems) : null;
    }

    /**
     * 구매자 성명 및 생년월일이 평문으로 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayReserveRequest[merchantPayKey=" + merchantPayKey
                + ", productName=" + productName
                + ", productCount=" + productCount
                + ", totalPayAmount=" + totalPayAmount
                + ", purchaserName=" + (purchaserName != null ? "[MASKED]" : "null")
                + ", purchaserBirthday=" + (purchaserBirthday != null ? "[MASKED]" : "null") + "]";
    }
}
