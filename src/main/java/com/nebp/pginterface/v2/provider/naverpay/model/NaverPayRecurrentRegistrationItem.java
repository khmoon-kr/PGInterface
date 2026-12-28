package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 자동결제 등록 내역 조회({@code recurrent/v1/list}) 응답의 개별 등록 항목({@code body.list[]})을
 * 표현하는 불변 레코드입니다.
 *
 * @param recurrentId 자동결제 등록번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param productCode 자동결제 상품 코드
 * @param naverPointUse 네이버포인트 우선 결제 사용 여부({@code Y} / {@code N})
 * @param primaryPayMeans 주 결제수단({@code CARD}, {@code BANK})
 * @param primaryPayMeansCorpCd 주 결제수단 카드사·은행 코드
 * @param primaryPayMeansNo 마스킹된 주 결제수단 번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param subPayMeans 보조 결제수단({@code NCASH} 등)
 * @param subPayMeansCorpCd 보조 결제수단 기관 코드
 * @param subPayMeansNo 마스킹된 보조 결제수단 번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param recurrentState 자동결제 등록 상태({@code VALID}: 유효, {@code EXPIRED}: 해지)
 * @param registYmdt 등록 일시({@code yyyyMMddHHmmss})
 * @param expireYmdt 해지 일시({@code yyyyMMddHHmmss})
 * @param expireRequester 해지 요청자 구분({@code 1}..{@code 4})
 * @param expireReason 해지 사유
 * @param expireRequesterId 해지 요청자 상세 식별자
 * @param subMerchantName 하부 가맹점명(선택)
 * @param subMerchantId 하부 가맹점 ID(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentRegistrationItem(
        String recurrentId,
        String productCode,
        String naverPointUse,
        String primaryPayMeans,
        String primaryPayMeansCorpCd,
        String primaryPayMeansNo,
        String subPayMeans,
        String subPayMeansCorpCd,
        String subPayMeansNo,
        String recurrentState,
        String registYmdt,
        String expireYmdt,
        String expireRequester,
        String expireReason,
        String expireRequesterId,
        String subMerchantName,
        String subMerchantId
) {

    /**
     * 자동결제 등록번호 및 주·보조 결제수단 번호를 {@code [MASKED]}로 치환한 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentRegistrationItem[recurrentId="
                + (recurrentId != null ? "[MASKED]" : "null")
                + ", productCode=" + productCode
                + ", primaryPayMeans=" + primaryPayMeans
                + ", primaryPayMeansNo=" + (primaryPayMeansNo != null ? "[MASKED]" : "null")
                + ", subPayMeansNo=" + (subPayMeansNo != null ? "[MASKED]" : "null")
                + ", recurrentState=" + recurrentState + "]";
    }
}
