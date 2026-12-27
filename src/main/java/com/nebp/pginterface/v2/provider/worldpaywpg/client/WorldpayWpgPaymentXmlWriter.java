package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgBrowserInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCreateTokenOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgExternalThreeDsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgSessionInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgShopperInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgStoredCredentialsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgThreeDsFlexOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgThreeDsCompleteRequest;
import java.util.Objects;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.springframework.util.StringUtils;

/**
 * 월드페이 WPG 결제 승인({@link WorldpayWpgPaymentRequest}) 및 3DS 완료
 * ({@link WorldpayWpgThreeDsCompleteRequest}) 요청 레코드를 {@code paymentService_v1.dtd}
 * 요소 순서에 맞춰 XML 문자열로 직렬화하는 내부 작성기 클래스입니다.
 */
final class WorldpayWpgPaymentXmlWriter {

    /**
     * 내부 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgPaymentXmlWriter() {
    }

    /**
     * Direct 카드·토큰 승인 요청 DTO를 {@code <submit><order ...>} XML 문서로 변환합니다.
     *
     * @param request 결제 승인 요청 레코드(필수)
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String toSubmitPaymentXml(WorldpayWpgPaymentRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String orderCode = WorldpayWpgXmlSupport.requireText(request.orderCode(), "orderCode");
        String description = WorldpayWpgXmlSupport.requireText(request.description(), "description");
        if ((request.card() == null) == (request.tokenInstrument() == null)) {
            throw new IllegalArgumentException("Exactly one of card or tokenInstrument must be provided");
        }

        return WorldpayWpgXmlSupport.writeDocument(request.merchantCode(), writer -> {
            writer.writeStartElement("submit");
            writer.writeStartElement("order");
            writer.writeAttribute("orderCode", orderCode);
            if (request.captureDelay() != null) {
                writer.writeAttribute("captureDelay", String.valueOf(request.captureDelay()));
            }
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "description", description);
            WorldpayWpgXmlSupport.writeAmount(writer, request.amount());
            writePaymentDetails(writer, request);
            writeShopper(writer, request.shopper());
            writeOrderExtensions(writer, request);
            writer.writeEndElement();
            writer.writeEndElement();
        });
    }

    /**
     * 3DS Challenge 완료 후 2차 승인 요청 DTO를 {@code <submit><order><info3DSecure>...} XML로 변환합니다.
     *
     * @param request 3DS 완료 요청 레코드(필수)
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String toThreeDsCompleteXml(WorldpayWpgThreeDsCompleteRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String orderCode = WorldpayWpgXmlSupport.requireText(request.orderCode(), "orderCode");
        String sessionId = WorldpayWpgXmlSupport.requireText(request.sessionId(), "sessionId");

        return WorldpayWpgXmlSupport.writeDocument(request.merchantCode(), writer -> {
            writer.writeStartElement("submit");
            writer.writeStartElement("order");
            writer.writeAttribute("orderCode", orderCode);
            writer.writeStartElement("info3DSecure");
            if (StringUtils.hasText(request.paResponse())) {
                WorldpayWpgXmlSupport.writeElementIfHasText(writer, "paResponse", request.paResponse());
            } else {
                writer.writeEmptyElement("completedAuthentication");
            }
            writer.writeEndElement();
            writer.writeEmptyElement("session");
            writer.writeAttribute("id", sessionId);
            writer.writeEndElement();
            writer.writeEndElement();
        });
    }

    /**
     * {@code <paymentDetails>} 요소와 하위의 카드/토큰, 세션, Stored Credentials, 외부 3DS 정보를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param request 결제 승인 요청 레코드
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    private static void writePaymentDetails(XMLStreamWriter writer, WorldpayWpgPaymentRequest request)
            throws XMLStreamException {
        writer.writeStartElement("paymentDetails");
        WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "action", request.paymentDetailsAction());
        if (request.card() != null) {
            WorldpayWpgInstrumentXmlWriter.writeCardSsl(writer, request.card());
        } else {
            WorldpayWpgInstrumentXmlWriter.writeTokenSsl(writer, request.tokenInstrument());
        }
        writeSession(writer, request.session());
        writeStoredCredentials(writer, request.storedCredentials());
        writeExternalThreeDs(writer, request.externalThreeDs());
        writer.writeEndElement();
    }

    /**
     * 세션 정보({@code <session>})를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param session 세션 정보(선택)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    private static void writeSession(XMLStreamWriter writer, WorldpayWpgSessionInfo session)
            throws XMLStreamException {
        if (session == null) {
            return;
        }
        writer.writeEmptyElement("session");
        WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "shopperIPAddress", session.shopperIpAddress());
        WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "id", session.id());
    }

    /**
     * Stored Credentials({@code <storedCredentials>}) 요소를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param stored Stored Credentials 정보(선택)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    private static void writeStoredCredentials(XMLStreamWriter writer, WorldpayWpgStoredCredentialsInfo stored)
            throws XMLStreamException {
        if (stored == null) {
            return;
        }
        writer.writeStartElement("storedCredentials");
        WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "usage", stored.usage());
        WorldpayWpgXmlSupport.writeAttrIfHasText(
                writer, "customerInitiatedReason", stored.customerInitiatedReason());
        WorldpayWpgXmlSupport.writeAttrIfHasText(
                writer, "merchantInitiatedReason", stored.merchantInitiatedReason());
        WorldpayWpgXmlSupport.writeElementIfHasText(
                writer, "schemeTransactionIdentifier", stored.schemeTransactionIdentifier());
        writer.writeEndElement();
    }

    /**
     * 외부 MPI에서 인증된 {@code <info3DSecure>} 요소를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param ext 외부 3DS 인증 데이터(선택)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    private static void writeExternalThreeDs(XMLStreamWriter writer, WorldpayWpgExternalThreeDsInfo ext)
            throws XMLStreamException {
        if (ext == null) {
            return;
        }
        writer.writeStartElement("info3DSecure");
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "threeDSVersion", ext.threeDsVersion());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "dsTransactionId", ext.dsTransactionId());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "cavv", ext.cavv());
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "eci", ext.eci());
        writer.writeEndElement();
    }

    /**
     * {@code <shopper>} 및 하위 {@code <browser>} 요소를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param shopper 구매자 정보(선택)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    private static void writeShopper(XMLStreamWriter writer, WorldpayWpgShopperInfo shopper)
            throws XMLStreamException {
        if (shopper == null) {
            return;
        }
        writer.writeStartElement("shopper");
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "shopperEmailAddress", shopper.shopperEmailAddress());
        WorldpayWpgXmlSupport.writeElementIfHasText(
                writer, "authenticatedShopperID", shopper.authenticatedShopperId());
        WorldpayWpgBrowserInfo browser = shopper.browser();
        if (browser != null) {
            writer.writeStartElement("browser");
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "acceptHeader", browser.acceptHeader());
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "userAgentHeader", browser.userAgentHeader());
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "timeZone", browser.timeZone());
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "browserLanguage", browser.browserLanguage());
            writeStringValueIfNotNull(writer, "browserJavaEnabled", browser.browserJavaEnabled());
            writeStringValueIfNotNull(writer, "browserJavaScriptEnabled", browser.browserJavaScriptEnabled());
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "browserColourDepth", browser.browserColourDepth());
            writeStringValueIfNotNull(writer, "browserScreenHeight", browser.browserScreenHeight());
            writeStringValueIfNotNull(writer, "browserScreenWidth", browser.browserScreenWidth());
            writer.writeEndElement();
        }
        writer.writeEndElement();
    }

    /**
     * {@code <order>} 하위의 토큰 생성, 동적 MCC·상호작용 유형 및 3DS Flex {@code <additional3DSData>}를 기록합니다.
     *
     * @param writer StAX 작성기
     * @param request 결제 승인 요청 레코드
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    private static void writeOrderExtensions(XMLStreamWriter writer, WorldpayWpgPaymentRequest request)
            throws XMLStreamException {
        WorldpayWpgCreateTokenOption tokenOpt = request.createToken();
        if (tokenOpt != null) {
            writer.writeStartElement("createToken");
            WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "tokenScope", tokenOpt.tokenScope());
            WorldpayWpgXmlSupport.writeElementIfHasText(
                    writer, "tokenEventReference", tokenOpt.tokenEventReference());
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, "tokenReason", tokenOpt.tokenReason());
            writer.writeEndElement();
        }
        WorldpayWpgXmlSupport.writeElementIfHasText(writer, "dynamicMCC", request.dynamicMcc());
        if (StringUtils.hasText(request.dynamicInteractionType())) {
            writer.writeEmptyElement("dynamicInteractionType");
            writer.writeAttribute("type", request.dynamicInteractionType());
        }
        WorldpayWpgThreeDsFlexOption flex = request.threeDsFlex();
        if (flex != null) {
            writer.writeEmptyElement("additional3DSData");
            if (flex.dfReferenceId() != null) {
                writer.writeAttribute("dfReferenceId", flex.dfReferenceId());
            }
            WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "challengeWindowSize", flex.challengeWindowSize());
            WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "challengePreference", flex.challengePreference());
        }
    }

    /**
     * 객체가 {@code null}이 아닌 경우 {@code String.valueOf(value)}를 텍스트 요소로 기록합니다.
     *
     * @param writer StAX 작성기
     * @param tagName XML 태그명
     * @param value 기록할 값
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    private static void writeStringValueIfNotNull(XMLStreamWriter writer, String tagName, Object value)
            throws XMLStreamException {
        if (value != null) {
            WorldpayWpgXmlSupport.writeElementIfHasText(writer, tagName, String.valueOf(value));
        }
    }
}
