package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgChallengeDetailsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgExpiryDateInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgPaymentResultInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgTokenResultInfo;
import org.w3c.dom.Element;

/**
 * 월드페이 WPG {@code <orderStatus>} 및 {@code <ok>} 내부의 하위 도메인 요소
 * ({@code <payment>}, {@code <token>}, 3DS {@code <challengeRequired>}/{@code <requestInfo>},
 * {@code <amount>})를 불변 모델 레코드로 파싱하는 내부 헬퍼 클래스입니다.
 */
final class WorldpayWpgOrderStatusXmlParser {

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgOrderStatusXmlParser() {
    }

    /**
     * {@code <payment>} 요소를 {@link WorldpayWpgPaymentResultInfo}로 변환합니다.
     *
     * @param paymentEl {@code <payment>} 요소(없으면 {@code null})
     * @return 변환된 결제 결과 모델
     */
    static WorldpayWpgPaymentResultInfo parsePaymentResult(Element paymentEl) {
        if (paymentEl == null) {
            return null;
        }
        Element authIdEl = WorldpayWpgXmlSupport.firstChildElement(paymentEl, "AuthorisationId");
        Element isoEl = WorldpayWpgXmlSupport.firstChildElement(paymentEl, "ISO8583ReturnCode");
        Element cvcEl = WorldpayWpgXmlSupport.firstChildElement(paymentEl, "CVCResultCode");
        Element avsEl = WorldpayWpgXmlSupport.firstChildElement(paymentEl, "AVSResultCode");
        Element riskEl = WorldpayWpgXmlSupport.firstChildElement(paymentEl, "riskScore");
        Element schemeEl = WorldpayWpgXmlSupport.firstChildElement(paymentEl, "schemeResponse");
        return new WorldpayWpgPaymentResultInfo(
                WorldpayWpgXmlSupport.childText(paymentEl, "paymentMethod"),
                parseAmount(WorldpayWpgXmlSupport.firstChildElement(paymentEl, "amount")),
                WorldpayWpgXmlSupport.childText(paymentEl, "lastEvent"),
                WorldpayWpgXmlSupport.attrOrNull(authIdEl, "id"),
                WorldpayWpgXmlSupport.attrOrNull(isoEl, "code"),
                WorldpayWpgXmlSupport.attrOrNull(isoEl, "description"),
                WorldpayWpgXmlSupport.attrOrNull(cvcEl, "description"),
                WorldpayWpgXmlSupport.attrOrNull(avsEl, "description"),
                WorldpayWpgXmlSupport.childText(paymentEl, "cardNumber"),
                WorldpayWpgXmlSupport.attrOrNull(riskEl, "value"),
                WorldpayWpgXmlSupport.childText(schemeEl, "transactionIdentifier")
        );
    }

    /**
     * {@code <token>} 요소를 {@link WorldpayWpgTokenResultInfo}로 변환합니다.
     *
     * @param tokenEl {@code <token>} 요소(없으면 {@code null})
     * @return 변환된 토큰 결과 모델
     */
    static WorldpayWpgTokenResultInfo parseTokenResult(Element tokenEl) {
        if (tokenEl == null) {
            return null;
        }
        Element detailsEl = WorldpayWpgXmlSupport.firstChildElement(tokenEl, "tokenDetails");
        Element instrumentEl = WorldpayWpgXmlSupport.firstChildElement(tokenEl, "paymentInstrument");
        Element cardDetailsEl = WorldpayWpgXmlSupport.firstChildElement(instrumentEl, "cardDetails");
        Element expiryEl = WorldpayWpgXmlSupport.firstChildElement(cardDetailsEl, "expiryDate");
        Element dateEl = WorldpayWpgXmlSupport.firstChildElement(expiryEl, "date");
        Element derivedEl = WorldpayWpgXmlSupport.firstChildElement(cardDetailsEl, "derived");

        WorldpayWpgExpiryDateInfo expiry = (dateEl != null)
                ? new WorldpayWpgExpiryDateInfo(
                        parseIntOrNull(WorldpayWpgXmlSupport.attrOrNull(dateEl, "month")),
                        parseIntOrNull(WorldpayWpgXmlSupport.attrOrNull(dateEl, "year")))
                : null;
        return new WorldpayWpgTokenResultInfo(
                WorldpayWpgXmlSupport.childText(tokenEl, "authenticatedShopperID"),
                WorldpayWpgXmlSupport.attrOrNull(detailsEl, "tokenEvent"),
                WorldpayWpgXmlSupport.childText(detailsEl, "paymentTokenID"),
                WorldpayWpgXmlSupport.childText(tokenEl, "tokenEventReference"),
                WorldpayWpgXmlSupport.childText(tokenEl, "tokenReason"),
                expiry,
                WorldpayWpgXmlSupport.childText(cardDetailsEl, "cardHolderName"),
                WorldpayWpgXmlSupport.childText(derivedEl, "cardBrand"),
                WorldpayWpgXmlSupport.childText(derivedEl, "cardSubBrand"),
                WorldpayWpgXmlSupport.childText(derivedEl, "issuerCountryCode"),
                WorldpayWpgXmlSupport.childText(derivedEl, "obfuscatedPAN"),
                WorldpayWpgXmlSupport.childText(derivedEl, "bin")
        );
    }

    /**
     * {@code <orderStatus>} 하위의 3DS2 {@code <challengeRequired><threeDSChallengeDetails>} 또는
     * 3DS1 {@code <requestInfo><request3DSecure>} 요소를 추출합니다.
     *
     * @param orderStatusEl {@code <orderStatus>} 요소
     * @return 챌린지 정보가 존재하면 {@link WorldpayWpgChallengeDetailsInfo}, 없으면 {@code null}
     */
    static WorldpayWpgChallengeDetailsInfo parseChallengeDetails(Element orderStatusEl) {
        Element challengeRequired = WorldpayWpgXmlSupport.firstChildElement(orderStatusEl, "challengeRequired");
        Element details = WorldpayWpgXmlSupport.firstChildElement(challengeRequired, "threeDSChallengeDetails");
        if (details != null) {
            return new WorldpayWpgChallengeDetailsInfo(
                    WorldpayWpgXmlSupport.childText(details, "threeDSVersion"),
                    WorldpayWpgXmlSupport.childText(details, "transactionId3DS"),
                    WorldpayWpgXmlSupport.childText(details, "acsURL"),
                    WorldpayWpgXmlSupport.childText(details, "payload"),
                    null,
                    null
            );
        }
        Element reqInfo = WorldpayWpgXmlSupport.firstChildElement(orderStatusEl, "requestInfo");
        Element req3ds = WorldpayWpgXmlSupport.firstChildElement(reqInfo, "request3DSecure");
        if (req3ds != null) {
            return new WorldpayWpgChallengeDetailsInfo(
                    "1.0.2",
                    null,
                    null,
                    null,
                    WorldpayWpgXmlSupport.childText(req3ds, "paRequest"),
                    WorldpayWpgXmlSupport.childText(req3ds, "issuerURL")
            );
        }
        return null;
    }

    /**
     * {@code <amount>} 요소를 {@link WorldpayWpgAmountInfo}로 파싱합니다.
     *
     * @param amountEl {@code <amount>} 요소
     * @return 파싱된 금액 모델({@code amountEl}이 {@code null}이면 {@code null})
     */
    static WorldpayWpgAmountInfo parseAmount(Element amountEl) {
        if (amountEl == null) {
            return null;
        }
        String exponentText = WorldpayWpgXmlSupport.attrOrNull(amountEl, "exponent");
        String valueText = WorldpayWpgXmlSupport.attrOrNull(amountEl, "value");
        return new WorldpayWpgAmountInfo(
                WorldpayWpgXmlSupport.attrOrNull(amountEl, "currencyCode"),
                parseIntOrNull(exponentText),
                (valueText != null) ? Long.valueOf(valueText) : null,
                WorldpayWpgXmlSupport.attrOrNull(amountEl, "debitCreditIndicator")
        );
    }

    /**
     * 문자열을 정수로 파싱하며 비어 있으면 {@code null}을 반환합니다.
     *
     * @param value 숫자 문자열
     * @return 파싱된 {@link Integer} 또는 {@code null}
     */
    private static Integer parseIntOrNull(String value) {
        return (value != null) ? Integer.valueOf(value) : null;
    }
}
