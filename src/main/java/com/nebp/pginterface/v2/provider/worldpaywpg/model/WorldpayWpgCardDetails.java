package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG Direct 카드 결제({@code <CARD-SSL>} 등)에 전달하는 원문 카드 수단 모델 레코드입니다.
 *
 * <p>민감 카드번호({@code cardNumber})와 보안 코드({@code cvc})를 보유하므로 {@link #toString()}에서
 * 평문 출력을 차단합니다.
 *
 * @param paymentTypeTag XML 카드 결제 태그명(미지정 시 기본값 {@code "CARD-SSL"}, 특정 브랜드 강제 시 {@code "VISA-SSL"} 등)
 * @param cardNumber 카드 번호(PAN)
 * @param expiryDate 카드 유효기간(월·연도)
 * @param cardHolderName 카드 소유자 영문명
 * @param cvc 카드 보안 코드(CVC/CVV, 선택)
 * @param cardAddress 청구지 주소(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgCardDetails(
        String paymentTypeTag,
        String cardNumber,
        WorldpayWpgExpiryDateInfo expiryDate,
        String cardHolderName,
        String cvc,
        WorldpayWpgAddressInfo cardAddress
) {

    /** 기본 WPG 통합 카드 결제 XML 요소명 */
    public static final String DEFAULT_PAYMENT_TYPE_TAG = "CARD-SSL";

    /**
     * 표준 {@code <CARD-SSL>} 태그 기반의 Direct 카드 결제 정보를 생성합니다.
     *
     * @param cardNumber 카드 번호(PAN)
     * @param expiryDate 카드 유효기간
     * @param cardHolderName 카드 소유자명
     * @param cvc 카드 보안 코드(선택)
     * @param cardAddress 청구지 주소(선택)
     * @return 생성된 {@link WorldpayWpgCardDetails}
     */
    public static WorldpayWpgCardDetails cardSsl(
            String cardNumber,
            WorldpayWpgExpiryDateInfo expiryDate,
            String cardHolderName,
            String cvc,
            WorldpayWpgAddressInfo cardAddress
    ) {
        return new WorldpayWpgCardDetails(
                DEFAULT_PAYMENT_TYPE_TAG,
                cardNumber,
                expiryDate,
                cardHolderName,
                cvc,
                cardAddress
        );
    }

    /**
     * 카드번호와 CVC가 평문으로 노출되지 않도록 마스킹한 문자열을 반환합니다.
     *
     * @return 민감 필드가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedPan = (cardNumber != null) ? "[MASKED]" : "null";
        String maskedCvc = (cvc != null) ? "[MASKED]" : "null";
        return "WorldpayWpgCardDetails[paymentTypeTag=" + paymentTypeTag
                + ", cardNumber=" + maskedPan
                + ", expiryDate=" + expiryDate
                + ", cardHolderName=" + cardHolderName
                + ", cvc=" + maskedCvc
                + ", cardAddress=" + cardAddress + "]";
    }
}
