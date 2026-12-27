package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAddressInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCardDetails;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgTokenInstrument;
import java.util.regex.Pattern;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.springframework.util.StringUtils;

/**
 * 월드페이 WPG {@code <paymentDetails>} 내부의 원문 카드({@code <CARD-SSL>} 등),
 * 저장 토큰({@code <TOKEN-SSL>}) 및 청구지 주소({@code <cardAddress>}) XML 요소를 직렬화하는
 * 내부 헬퍼 클래스입니다.
 */
final class WorldpayWpgInstrumentXmlWriter {

    private static final Pattern SAFE_XML_TAG_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_-]*$");

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgInstrumentXmlWriter() {
    }

    /**
     * {@code <CARD-SSL>} 등 원문 카드 요소를 DTD 요소 순서에 맞춰 기록합니다.
     *
     * @param writer StAX 작성기
     * @param card 원문 카드 상세 정보
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    static void writeCardSsl(XMLStreamWriter writer, WorldpayWpgCardDetails card)
            throws XMLStreamException {
        String tag = StringUtils.hasText(card.paymentTypeTag())
                ? card.paymentTypeTag()
                : WorldpayWpgCardDetails.DEFAULT_PAYMENT_TYPE_TAG;
        if (!SAFE_XML_TAG_PATTERN.matcher(tag).matches()) {
            throw new IllegalArgumentException("Invalid card paymentTypeTag: " + tag);
        }
        String pan = WorldpayWpgXmlSupport.requireText(card.cardNumber(), "card.cardNumber");
        String holder = WorldpayWpgXmlSupport.requireText(card.cardHolderName(), "card.cardHolderName");

        writer.writeStartElement(tag);
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "cardNumber", pan);
        WorldpayWpgXmlSupport.writeExpiryDate(writer, card.expiryDate());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "cardHolderName", holder);
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "cvc", card.cvc());
        writeCardAddress(writer, card.cardAddress());
        writer.writeEndElement();
    }

    /**
     * {@code <TOKEN-SSL>} 저장 토큰 결제수단 요소 및 선택적 카드 오버라이드 정보를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param token 저장 토큰 결제수단 정보
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    static void writeTokenSsl(XMLStreamWriter writer, WorldpayWpgTokenInstrument token)
            throws XMLStreamException {
        String tokenId = WorldpayWpgXmlSupport.requireText(token.paymentTokenId(), "tokenInstrument.paymentTokenId");
        String scope = StringUtils.hasText(token.tokenScope()) ? token.tokenScope() : "shopper";

        writer.writeStartElement("TOKEN-SSL");
        writer.writeAttribute("tokenScope", scope);
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "paymentTokenID", tokenId);
        if (hasTokenCardOverrides(token)) {
            writer.writeStartElement("paymentInstrument");
            writer.writeStartElement("cardDetails");
            if (token.expiryDate() != null) {
                WorldpayWpgXmlSupport.writeExpiryDate(writer, token.expiryDate());
            }
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "cardHolderName", token.cardHolderName());
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "cvc", token.cvc());
            writeCardAddress(writer, token.cardAddress());
            writer.writeEndElement();
            writer.writeEndElement();
        }
        writer.writeEndElement();
    }

    /**
     * 토큰 결제 시 CVC, 유효기간, 소유자명, 청구지 주소 오버라이드가 하나라도 포함되었는지 판별합니다.
     *
     * @param token 저장 토큰 결제수단 정보
     * @return 오버라이드 항목이 존재하면 {@code true}
     */
    private static boolean hasTokenCardOverrides(WorldpayWpgTokenInstrument token) {
        return StringUtils.hasText(token.cvc())
                || token.expiryDate() != null
                || StringUtils.hasText(token.cardHolderName())
                || token.cardAddress() != null;
    }

    /**
     * 청구지 주소가 존재하는 경우 {@code <cardAddress><address>...</address></cardAddress>}를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param address 청구지 주소(선택)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    static void writeCardAddress(XMLStreamWriter writer, WorldpayWpgAddressInfo address)
            throws XMLStreamException {
        if (address == null) {
            return;
        }
        writer.writeStartElement("cardAddress");
        writer.writeStartElement("address");
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "firstName", address.firstName());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "lastName", address.lastName());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "address1", address.address1());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "address2", address.address2());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "address3", address.address3());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "postalCode", address.postalCode());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "city", address.city());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "state", address.state());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "countryCode", address.countryCode());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "telephoneNumber", address.telephoneNumber());
        writer.writeEndElement();
        writer.writeEndElement();
    }
}
