package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgExpiryDateInfo;
import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Locale;
import java.util.Objects;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * 월드페이 WPG {@code paymentService} v1.4 XML 생성(StAX) 및 XXE(XML External Entity) 차단
 * DOM 파싱에 필요한 저수준 XML 유틸리티 클래스입니다.
 */
final class WorldpayWpgXmlSupport {

    /** 월드페이 WPG 표준 DTD 선언 문자열 */
    static final String DOCTYPE_DECLARATION =
            "<!DOCTYPE paymentService PUBLIC \"-//WorldPay//DTD WorldPay PaymentService v1//EN\""
                    + " \"http://dtd.worldpay.com/paymentService_v1.dtd\">";

    /** 월드페이 WPG {@code paymentService} 루트 버전 속성값 */
    static final String PAYMENT_SERVICE_VERSION = "1.4";

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgXmlSupport() {
    }

    /**
     * 문자열 필드가 비어 있지 않은지 검증하고 원본 값을 반환합니다.
     *
     * @param value 검증할 문자열
     * @param fieldName 예외 메시지에 표기할 필드명
     * @return 검증된 문자열
     */
    static String requireText(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }

    /**
     * XML 선언, WPG {@code DOCTYPE} 및 {@code <paymentService version="1.4" merchantCode="...">}
     * 루트 요소를 생성하고 본문 작성 콜백을 실행해 완성된 XML 문자열을 반환합니다.
     *
     * @param merchantCode 가맹점 코드(필수)
     * @param bodyWriter 루트 요소 내부를 작성할 콜백
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String writeDocument(String merchantCode, XmlBodyWriter bodyWriter) {
        String safeMerchantCode = requireText(merchantCode, "merchantCode");
        StringWriter buffer = new StringWriter(512);
        try {
            XMLStreamWriter writer = XMLOutputFactory.newInstance().createXMLStreamWriter(buffer);
            writer.writeStartDocument("UTF-8", "1.0");
            writer.writeDTD(DOCTYPE_DECLARATION);
            writer.writeStartElement("paymentService");
            writer.writeAttribute("version", PAYMENT_SERVICE_VERSION);
            writer.writeAttribute("merchantCode", safeMerchantCode);
            bodyWriter.write(writer);
            writer.writeEndElement();
            writer.writeEndDocument();
            writer.flush();
            writer.close();
            return buffer.toString();
        } catch (XMLStreamException ex) {
            throw new IllegalStateException("Failed to serialize Worldpay WPG XML request", ex);
        }
    }

    /**
     * 텍스트 값이 비어 있지 않은 경우에만 단일 텍스트 자식 요소를 기록합니다.
     *
     * @param writer StAX {@link XMLStreamWriter}
     * @param tagName XML 태그 이름
     * @param text 기록할 텍스트 값(비어 있으면 생략)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    static void writeElementIfHasText(XMLStreamWriter writer, String tagName, String text)
            throws XMLStreamException {
        if (StringUtils.hasText(text)) {
            writer.writeStartElement(tagName);
            writer.writeCharacters(text);
            writer.writeEndElement();
        }
    }

    /**
     * 속성 값이 비어 있지 않은 경우에만 현재 열린 요소에 XML 속성을 기록합니다.
     *
     * @param writer StAX {@link XMLStreamWriter}
     * @param attrName XML 속성 이름
     * @param value 속성 값(비어 있으면 생략)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    static void writeAttrIfHasText(XMLStreamWriter writer, String attrName, String value)
            throws XMLStreamException {
        if (StringUtils.hasText(value)) {
            writer.writeAttribute(attrName, value);
        }
    }

    /**
     * {@link WorldpayWpgAmountInfo}를 WPG {@code <amount .../>} 빈 요소로 직렬화합니다.
     *
     * @param writer StAX {@link XMLStreamWriter}
     * @param amount 직렬화할 금액 정보(필수)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    static void writeAmount(XMLStreamWriter writer, WorldpayWpgAmountInfo amount)
            throws XMLStreamException {
        Objects.requireNonNull(amount, "amount must not be null");
        String currency = requireText(amount.currencyCode(), "amount.currencyCode");
        Objects.requireNonNull(amount.exponent(), "amount.exponent must not be null");
        Objects.requireNonNull(amount.value(), "amount.value must not be null");

        writer.writeEmptyElement("amount");
        writer.writeAttribute("currencyCode", currency);
        writer.writeAttribute("exponent", String.valueOf(amount.exponent()));
        writer.writeAttribute("value", String.valueOf(amount.value()));
        writeAttrIfHasText(writer, "debitCreditIndicator", amount.debitCreditIndicator());
    }

    /**
     * 카드 유효기간을 {@code <expiryDate><date month="MM" year="YYYY"/></expiryDate>} 구조로 기록합니다.
     *
     * @param writer StAX {@link XMLStreamWriter}
     * @param expiry 유효기간 정보(필수)
     * @throws XMLStreamException XML 기록 중 오류가 발생한 경우
     */
    static void writeExpiryDate(XMLStreamWriter writer, WorldpayWpgExpiryDateInfo expiry)
            throws XMLStreamException {
        Objects.requireNonNull(expiry, "expiryDate must not be null");
        Objects.requireNonNull(expiry.month(), "expiryDate.month must not be null");
        Objects.requireNonNull(expiry.year(), "expiryDate.year must not be null");

        writer.writeStartElement("expiryDate");
        writer.writeEmptyElement("date");
        writer.writeAttribute("month", String.format(Locale.ROOT, "%02d", expiry.month()));
        writer.writeAttribute("year", String.valueOf(expiry.year()));
        writer.writeEndElement();
    }

    /**
     * 외부 일반·파라미터 엔티티 및 외부 DTD 네트워크 로딩을 완전히 비활성화하고
     * 빈 {@code EntityResolver}를 적용해 XXE·SSRF 없이 WPG 응답 XML을 DOM {@link Document}로 파싱합니다.
     *
     * @param xmlBytes 파싱할 UTF-8 XML 바이트 배열
     * @return 파싱된 DOM {@link Document}
     * @throws Exception XML 구문 오류 또는 파서 설정 오류가 발생한 경우
     */
    static Document parseXmlDocument(byte[] xmlBytes) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);

        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
        return builder.parse(new ByteArrayInputStream(xmlBytes));
    }

    /**
     * 부모 요소의 직계 자식 중 지정한 태그 이름을 가진 첫 번째 {@link Element}를 조회합니다.
     *
     * @param parent 검색할 부모 요소
     * @param tagName 찾을 자식 태그 이름
     * @return 매칭되는 첫 직계 자식 {@link Element}(없으면 {@code null})
     */
    static Element firstChildElement(Element parent, String tagName) {
        if (parent == null) {
            return null;
        }
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node.getNodeType() == Node.ELEMENT_NODE && tagName.equals(node.getNodeName())) {
                return (Element) node;
            }
        }
        return null;
    }

    /**
     * 부모 요소의 직계 자식 요소 텍스트(CDATA 포함)를 앞뒤 공백 제거 후 반환합니다.
     *
     * @param parent 검색할 부모 요소
     * @param tagName 찾을 자식 태그 이름
     * @return 텍스트 값(자식이 없거나 공백이면 {@code null})
     */
    static String childText(Element parent, String tagName) {
        Element child = firstChildElement(parent, tagName);
        if (child == null) {
            return null;
        }
        String text = child.getTextContent();
        return (text != null && !text.isBlank()) ? text.trim() : null;
    }

    /**
     * 요소의 지정된 속성 값을 조회하며 비어 있으면 {@code null}을 반환합니다.
     *
     * @param element 속성을 조회할 요소
     * @param attrName 속성 이름
     * @return 속성 문자열(미존재 또는 공백이면 {@code null})
     */
    static String attrOrNull(Element element, String attrName) {
        if (element == null || !element.hasAttribute(attrName)) {
            return null;
        }
        String value = element.getAttribute(attrName);
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * {@code <paymentService>} 루트 요소 내부 XML 본문을 기록하는 함수형 인터페이스입니다.
     */
    @FunctionalInterface
    interface XmlBodyWriter {

        /**
         * 주어진 {@link XMLStreamWriter}에 하위 XML 요소를 기록합니다.
         *
         * @param writer StAX XML 작성기
         * @throws XMLStreamException XML 스트림 기록 중 오류가 발생한 경우
         */
        void write(XMLStreamWriter writer) throws XMLStreamException;
    }
}
