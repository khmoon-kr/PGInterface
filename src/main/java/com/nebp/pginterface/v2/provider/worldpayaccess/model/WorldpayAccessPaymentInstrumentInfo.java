package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 승인·조회 응답의 마스킹된 카드 결제수단 메타데이터({@code paymentInstrument},
 * {@code updatedPaymentInstrument})를 담는 모델 레코드입니다.
 *
 * @param type 응답 결제수단 유형(예: {@code "card/plain+masked"})
 * @param cardBin 카드 앞 6~8자리 BIN 번호
 * @param lastFour 카드 끝 4자리 번호
 * @param countryCode 카드 발급 국가 코드(ISO 3166-1 alpha-2)
 * @param expiryDate 카드 유효기간(월·연도)
 * @param cardBrand 카드 브랜드 식별자(예: {@code "visa"}, {@code "mastercard"})
 * @param fundingType 자금 유형(예: {@code "credit"}, {@code "debit"}, {@code "prepaid"})
 * @param category 카드 등급·용도 구분(예: {@code "consumer"}, {@code "commercial"})
 * @param issuerName 카드 발급 금융기관명
 * @param paymentAccountReference 카드 네트워크 고유 계좌 참조 식별자(PAR)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessPaymentInstrumentInfo(
        String type,
        String cardBin,
        String lastFour,
        String countryCode,
        WorldpayAccessExpiryDateInfo expiryDate,
        String cardBrand,
        String fundingType,
        String category,
        String issuerName,
        String paymentAccountReference
) {
}
