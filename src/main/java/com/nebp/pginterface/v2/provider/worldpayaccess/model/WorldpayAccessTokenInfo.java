package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 결제 요청에 {@code tokenCreation}을 포함했을 때 승인 응답과 함께 발급되는 월드페이 저장 카드 토큰
 * ({@code token}) 모델 레코드입니다.
 *
 * <p>재결제에 사용되는 토큰 {@code href}·{@code tokenId} 및 카드 번호를 포함하므로
 * {@link #toString()}에서 평문 출력을 차단합니다.
 *
 * @param href 후속 CIT/MIT 결제 시 {@code paymentInstrument.href}로 전달할 토큰 리소스 URL
 * @param tokenId 발급된 월드페이 토큰 식별자
 * @param tokenExpiryDateTime 토큰 만료 일시(ISO-8601 문자열)
 * @param cardNumber 마스킹된 카드 번호 문자열
 * @param cardHolderName 카드 소유자명
 * @param cardExpiry 카드 유효기간(월·연도)
 * @param bin 카드 앞 6~8자리 BIN 번호
 * @param fundingType 카드 자금 유형(예: {@code "credit"}, {@code "debit"})
 * @param schemeReference 토큰 발급 거래의 카드사 스킴 참조 번호
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessTokenInfo(
        String href,
        String tokenId,
        String tokenExpiryDateTime,
        String cardNumber,
        String cardHolderName,
        WorldpayAccessExpiryDateInfo cardExpiry,
        String bin,
        String fundingType,
        String schemeReference
) {

    /**
     * 토큰 {@code href}, {@code tokenId}, {@code cardNumber}가 평문으로 노출되지 않도록 마스킹합니다.
     *
     * @return 민감 필드가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        return "WorldpayAccessTokenInfo[href=" + maskIfPresent(href)
                + ", tokenId=" + maskIfPresent(tokenId)
                + ", tokenExpiryDateTime=" + tokenExpiryDateTime
                + ", cardNumber=" + maskIfPresent(cardNumber)
                + ", cardHolderName=" + cardHolderName
                + ", cardExpiry=" + cardExpiry
                + ", bin=" + bin
                + ", fundingType=" + fundingType
                + ", schemeReference=" + schemeReference
                + "]";
    }

    /**
     * 값이 존재하면 {@code [MASKED]}를, {@code null}이면 {@code "null"}을 반환합니다.
     *
     * @param value 마스킹 여부를 판별할 필드 값
     * @return 마스킹된 문자열
     */
    private static String maskIfPresent(String value) {
        return (value != null) ? "[MASKED]" : "null";
    }
}
