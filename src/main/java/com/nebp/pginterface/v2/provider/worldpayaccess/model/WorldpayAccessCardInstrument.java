package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스(Worldpay Access) 결제 지시({@code instruction.paymentInstrument})에 전달하는
 * 카드 계열 결제수단(일반 PAN, Checkout 세션, 저장된 Worldpay 토큰, 네트워크 토큰) 모델 레코드입니다.
 *
 * <p>민감 카드·토큰·세션·암호문 필드를 보유하므로 {@link #toString()}에서 모든 민감 값을
 * {@code [MASKED]}로 치환해 로그 유출을 차단합니다.
 *
 * @param type 결제수단 유형({@code "plain"}, {@code "checkout"}, {@code "token"}, {@code "networkToken"} 등)
 * @param cardNumber 카드 번호(PAN) 또는 네트워크 토큰 번호(일반 카드·네트워크 토큰 시 사용)
 * @param cardHolderName 카드 소유자 영문 성명
 * @param expiryDate 카드 유효기간(월·연도)
 * @param cvc 카드 뒷면 보안 코드(CVC/CVV, 선택)
 * @param billingAddress 청구지 주소(AVS·3DS 권장 항목, 선택)
 * @param sessionHref 월드페이 Checkout SDK로 생성한 암호화 세션 URL({@code type = "checkout"} 시 사용)
 * @param href 저장된 월드페이 토큰 리소스 URL({@code type = "token"} 시 사용)
 * @param tokenId 저장된 월드페이 토큰 식별자(선택)
 * @param cryptogram 네트워크 토큰 단회성 암호문({@code type = "networkToken"} CIT 시 사용)
 * @param eci 네트워크 토큰 전자상거래 지시자(ECI, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessCardInstrument(
        String type,
        String cardNumber,
        String cardHolderName,
        WorldpayAccessExpiryDateInfo expiryDate,
        String cvc,
        WorldpayAccessBillingAddressInfo billingAddress,
        String sessionHref,
        String href,
        String tokenId,
        String cryptogram,
        String eci
) {

    /**
     * 원문 카드 번호(PAN) 기반 결제수단({@code type = "plain"})을 생성합니다.
     *
     * @param cardNumber 카드 번호(PAN)
     * @param cardHolderName 카드 소유자명
     * @param expiryDate 카드 유효기간
     * @param cvc 카드 보안 코드(선택)
     * @param billingAddress 청구지 주소(선택)
     * @return 생성된 {@link WorldpayAccessCardInstrument}
     */
    public static WorldpayAccessCardInstrument plain(
            String cardNumber,
            String cardHolderName,
            WorldpayAccessExpiryDateInfo expiryDate,
            String cvc,
            WorldpayAccessBillingAddressInfo billingAddress
    ) {
        return new WorldpayAccessCardInstrument(
                "plain", cardNumber, cardHolderName, expiryDate, cvc, billingAddress,
                null, null, null, null, null
        );
    }

    /**
     * 월드페이 Checkout SDK 세션 링크 기반 결제수단({@code type = "checkout"})을 생성합니다.
     *
     * @param sessionHref Checkout SDK가 발급한 세션 {@code href}
     * @param cardHolderName 카드 소유자명(선택)
     * @param billingAddress 청구지 주소(선택)
     * @return 생성된 {@link WorldpayAccessCardInstrument}
     */
    public static WorldpayAccessCardInstrument checkoutSession(
            String sessionHref,
            String cardHolderName,
            WorldpayAccessBillingAddressInfo billingAddress
    ) {
        return new WorldpayAccessCardInstrument(
                "checkout", null, cardHolderName, null, null, billingAddress,
                sessionHref, null, null, null, null
        );
    }

    /**
     * 저장된 월드페이 토큰 {@code href} 기반 결제수단({@code type = "token"})을 생성합니다.
     *
     * @param tokenHref 저장된 토큰 리소스 {@code href}
     * @param cvc CIT 재결제 시 선택적으로 전달하는 CVC(MIT 시 {@code null})
     * @return 생성된 {@link WorldpayAccessCardInstrument}
     */
    public static WorldpayAccessCardInstrument storedToken(String tokenHref, String cvc) {
        return new WorldpayAccessCardInstrument(
                "token", null, null, null, cvc, null,
                null, tokenHref, null, null, null
        );
    }

    /**
     * 민감 카드 번호, CVC, 세션·토큰 링크, 토큰 ID 및 암호문이 평문으로 출력되지 않도록 마스킹합니다.
     *
     * @return 민감 필드가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        return "WorldpayAccessCardInstrument[type=" + type
                + ", cardNumber=" + maskIfPresent(cardNumber)
                + ", cardHolderName=" + cardHolderName
                + ", expiryDate=" + expiryDate
                + ", cvc=" + maskIfPresent(cvc)
                + ", billingAddress=" + billingAddress
                + ", sessionHref=" + maskIfPresent(sessionHref)
                + ", href=" + maskIfPresent(href)
                + ", tokenId=" + maskIfPresent(tokenId)
                + ", cryptogram=" + maskIfPresent(cryptogram)
                + ", eci=" + eci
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
