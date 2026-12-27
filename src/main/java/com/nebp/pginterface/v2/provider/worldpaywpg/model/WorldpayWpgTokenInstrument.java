package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG에 저장된 토큰으로 CIT/MIT 재결제를 요청할 때 사용하는 {@code <TOKEN-SSL>}
 * 결제수단 모델 레코드입니다.
 *
 * <p>재결제 토큰 식별자({@code paymentTokenId})와 {@code cvc}는 {@link #toString()}에서
 * {@code [MASKED]}로 출력됩니다.
 *
 * @param tokenScope 토큰 범위({@code "shopper"} 또는 {@code "merchant"}, 미지정 시 {@code "shopper"})
 * @param paymentTokenId 발급받은 WPG 토큰 고유 식별자({@code <paymentTokenID>})
 * @param cvc CIT 토큰 결제 시 선택적으로 전달하는 보안 코드(MIT 시 {@code null})
 * @param expiryDate 토큰에 저장된 카드 유효기간을 일시 오버라이드할 때 전달하는 유효기간(선택)
 * @param cardHolderName 카드 소유자명 오버라이드(선택)
 * @param cardAddress 청구지 주소 오버라이드(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgTokenInstrument(
        String tokenScope,
        String paymentTokenId,
        String cvc,
        WorldpayWpgExpiryDateInfo expiryDate,
        String cardHolderName,
        WorldpayWpgAddressInfo cardAddress
) {

    /**
     * 구매자 범위({@code tokenScope="shopper"}) 저장 토큰 결제수단을 생성합니다.
     *
     * @param paymentTokenId 저장된 토큰 ID
     * @param cvc CIT 재결제 시 보안 코드(MIT인 경우 {@code null})
     * @return 생성된 {@link WorldpayWpgTokenInstrument}
     */
    public static WorldpayWpgTokenInstrument shopperToken(String paymentTokenId, String cvc) {
        return new WorldpayWpgTokenInstrument("shopper", paymentTokenId, cvc, null, null, null);
    }

    /**
     * 가맹점 범위({@code tokenScope="merchant"}) 저장 토큰 결제수단을 생성합니다.
     *
     * @param paymentTokenId 저장된 가맹점 토큰 ID
     * @param cvc CIT 재결제 시 보안 코드(MIT인 경우 {@code null})
     * @return 생성된 {@link WorldpayWpgTokenInstrument}
     */
    public static WorldpayWpgTokenInstrument merchantToken(String paymentTokenId, String cvc) {
        return new WorldpayWpgTokenInstrument("merchant", paymentTokenId, cvc, null, null, null);
    }

    /**
     * 토큰 ID와 CVC가 평문으로 노출되지 않도록 마스킹한 문자열을 반환합니다.
     *
     * @return 민감 필드가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedToken = (paymentTokenId != null) ? "[MASKED]" : "null";
        String maskedCvc = (cvc != null) ? "[MASKED]" : "null";
        return "WorldpayWpgTokenInstrument[tokenScope=" + tokenScope
                + ", paymentTokenId=" + maskedToken
                + ", cvc=" + maskedCvc
                + ", expiryDate=" + expiryDate
                + ", cardHolderName=" + cardHolderName
                + ", cardAddress=" + cardAddress + "]";
    }
}
