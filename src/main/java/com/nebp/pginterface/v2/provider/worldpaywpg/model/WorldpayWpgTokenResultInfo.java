package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 WPG {@code <orderStatus><token>} 응답 요소로 반환되는 발급·매칭 토큰 상세 정보를 담는
 * 모델 레코드입니다.
 *
 * <p>재결제 토큰 식별자({@code paymentTokenId})는 {@link #toString()}에서 {@code [MASKED]}로 출력됩니다.
 *
 * @param authenticatedShopperId 매핑된 고유 구매자 식별자(가맹점 토큰인 경우 {@code null})
 * @param tokenEvent 토큰 생성 이벤트 상태(예: {@code "NEW"}, {@code "MATCH"}, {@code "CONFLICT"})
 * @param paymentTokenId 발급·조회된 WPG 토큰 식별자({@code <paymentTokenID>})
 * @param tokenEventReference 토큰 이벤트 참조 번호
 * @param tokenReason 토큰 생성 사유
 * @param cardExpiryDate 토큰에 연결된 카드 유효기간
 * @param cardHolderName 카드 소유자명
 * @param cardBrand 파생된 카드 브랜드(예: {@code "VISA"}, {@code "ECMC"})
 * @param cardSubBrand 파생된 카드 세부 브랜드(예: {@code "VISA_CREDIT"}, {@code "VISA_DEBIT"})
 * @param issuerCountryCode 카드 발급 국가 코드
 * @param obfuscatedPan 마스킹된 카드 번호(예: {@code "4444********1111"})
 * @param bin 카드 BIN 번호(3DS Flex 토큰 재결제 DDC에 활용)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayWpgTokenResultInfo(
        String authenticatedShopperId,
        String tokenEvent,
        String paymentTokenId,
        String tokenEventReference,
        String tokenReason,
        WorldpayWpgExpiryDateInfo cardExpiryDate,
        String cardHolderName,
        String cardBrand,
        String cardSubBrand,
        String issuerCountryCode,
        String obfuscatedPan,
        String bin
) {

    /**
     * 발급된 {@code paymentTokenId}가 평문으로 노출되지 않도록 마스킹한 문자열을 반환합니다.
     *
     * @return {@code paymentTokenId}가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedToken = (paymentTokenId != null) ? "[MASKED]" : "null";
        return "WorldpayWpgTokenResultInfo[authenticatedShopperId=" + authenticatedShopperId
                + ", tokenEvent=" + tokenEvent
                + ", paymentTokenId=" + maskedToken
                + ", tokenEventReference=" + tokenEventReference
                + ", tokenReason=" + tokenReason
                + ", cardExpiryDate=" + cardExpiryDate
                + ", cardHolderName=" + cardHolderName
                + ", cardBrand=" + cardBrand
                + ", cardSubBrand=" + cardSubBrand
                + ", issuerCountryCode=" + issuerCountryCode
                + ", obfuscatedPan=" + obfuscatedPan
                + ", bin=" + bin + "]";
    }
}
