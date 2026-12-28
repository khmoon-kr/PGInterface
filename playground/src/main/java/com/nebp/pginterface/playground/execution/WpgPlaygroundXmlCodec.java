package com.nebp.pginterface.playground.execution;

import com.nebp.pginterface.playground.capture.MockWireRegistry.CapturedWire;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAddressInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgBrowserInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCardDetails;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCreateTokenOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgExpiryDateInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgExternalThreeDsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgSessionInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgShopperInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgStoredCredentialsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgThreeDsFlexOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgTokenInstrument;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelOrRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCaptureRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgOrderInquiryRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgThreeDsCompleteRequest;
import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * 플레이그라운드의 Worldpay WPG XML 에디터에 입력된 {@code paymentService v1.4} XML 원문을
 * XXE 차단 DOM 파서로 읽어 {@code PGInterface} SDK의 불변 요청 레코드({@code WorldpayWpg*Request})로 변환하고,
 * 수신된 WPG 응답 XML을 가독성 있게 들여쓰기 포맷팅하는 플레이그라운드 전용 코덱입니다.
 */
public final class WpgPlaygroundXmlCodec {

    private static final String WPG_DOCTYPE =
            "<!DOCTYPE paymentService PUBLIC \"-//WorldPay//DTD WorldPay PaymentService v1//EN\""
                    + " \"http://dtd.worldpay.com/paymentService_v1.dtd\">";

    private static final Set<String> NON_CARD_PAYMENT_DETAIL_TAGS = Set.of(
            "TOKEN-SSL", "session", "storedCredentials", "info3DSecure"
    );

    private WpgPlaygroundXmlCodec() {
    }

    public static boolean looksLikeXml(String raw) {
        return StringUtils.hasText(raw) && raw.trim().startsWith("<");
    }

    public static WorldpayWpgPaymentRequest parseAuthorizeXml(String xml) {
        Element root = parseRoot(xml);
        String merchantCode = attr(root, "merchantCode");
        Element submit = requireChild(root, "submit");
        Element order = requireChild(submit, "order");

        String orderCode = attr(order, "orderCode");
        Integer captureDelay = intOrNull(attr(order, "captureDelay"));
        String description = childText(order, "description");
        WorldpayWpgAmountInfo amount = parseAmount(requireChild(order, "amount"));

        Element paymentDetails = requireChild(order, "paymentDetails");
        String action = attr(paymentDetails, "action");

        WorldpayWpgCardDetails card = null;
        WorldpayWpgTokenInstrument tokenInstrument = null;
        Element tokenEl = firstChild(paymentDetails, "TOKEN-SSL");
        if (tokenEl != null) {
            tokenInstrument = parseTokenSsl(tokenEl);
        } else {
            Element cardEl = findCardSslElement(paymentDetails);
            if (cardEl != null) {
                card = parseCardSsl(cardEl);
            }
        }

        WorldpayWpgSessionInfo session = parseSession(firstChild(paymentDetails, "session"));
        WorldpayWpgStoredCredentialsInfo stored =
                parseStoredCredentials(firstChild(paymentDetails, "storedCredentials"));
        WorldpayWpgExternalThreeDsInfo ext3ds =
                parseExternalThreeDs(firstChild(paymentDetails, "info3DSecure"));
        WorldpayWpgShopperInfo shopper = parseShopper(firstChild(order, "shopper"));
        WorldpayWpgCreateTokenOption createToken = parseCreateToken(firstChild(order, "createToken"));
        WorldpayWpgThreeDsFlexOption flex = parseThreeDsFlex(firstChild(order, "additional3DSData"));
        String dynamicMcc = childText(order, "dynamicMCC");
        Element dynInterEl = firstChild(order, "dynamicInteractionType");
        String dynamicInteractionType = dynInterEl != null ? attr(dynInterEl, "type") : null;

        return new WorldpayWpgPaymentRequest(
                merchantCode,
                orderCode,
                captureDelay,
                description,
                amount,
                action,
                card,
                tokenInstrument,
                session,
                stored,
                ext3ds,
                shopper,
                createToken,
                flex,
                dynamicMcc,
                dynamicInteractionType
        );
    }

    public static WorldpayWpgThreeDsCompleteRequest parseThreeDsCompleteXml(String xml) {
        Element root = parseRoot(xml);
        String merchantCode = attr(root, "merchantCode");
        Element order = requireChild(requireChild(root, "submit"), "order");
        String orderCode = attr(order, "orderCode");
        Element info3d = firstChild(order, "info3DSecure");
        String paResponse = info3d != null ? childText(info3d, "paResponse") : null;
        Element sessionEl = firstChild(order, "session");
        String sessionId = sessionEl != null ? attr(sessionEl, "id") : null;
        return new WorldpayWpgThreeDsCompleteRequest(merchantCode, orderCode, sessionId, paResponse);
    }

    public static WorldpayWpgCaptureRequest parseCaptureXml(String xml) {
        Element root = parseRoot(xml);
        String merchantCode = attr(root, "merchantCode");
        Element orderMod = requireChild(requireChild(root, "modify"), "orderModification");
        String orderCode = attr(orderMod, "orderCode");
        Element captureEl = requireChild(orderMod, "capture");
        WorldpayWpgAmountInfo amount = parseAmount(requireChild(captureEl, "amount"));
        return new WorldpayWpgCaptureRequest(
                merchantCode,
                orderCode,
                amount,
                attr(captureEl, "reference"),
                intOrNull(attr(captureEl, "sequenceNumber")),
                intOrNull(attr(captureEl, "totalCount"))
        );
    }

    public static WorldpayWpgCancelRequest parseCancelXml(String xml) {
        Element root = parseRoot(xml);
        String merchantCode = attr(root, "merchantCode");
        Element orderMod = requireChild(requireChild(root, "modify"), "orderModification");
        String orderCode = attr(orderMod, "orderCode");
        Element cancelEl = requireChild(orderMod, "cancel");
        Element amountEl = firstChild(cancelEl, "amount");
        return new WorldpayWpgCancelRequest(
                merchantCode,
                orderCode,
                amountEl != null ? parseAmount(amountEl) : null
        );
    }

    public static WorldpayWpgRefundRequest parseRefundXml(String xml) {
        Element root = parseRoot(xml);
        String merchantCode = attr(root, "merchantCode");
        Element orderMod = requireChild(requireChild(root, "modify"), "orderModification");
        String orderCode = attr(orderMod, "orderCode");
        Element refundEl = requireChild(orderMod, "refund");
        WorldpayWpgAmountInfo amount = parseAmount(requireChild(refundEl, "amount"));
        String fastAttr = attr(refundEl, "fastRefund");
        Boolean fastRefund = fastAttr != null ? Boolean.valueOf(fastAttr) : null;
        return new WorldpayWpgRefundRequest(
                merchantCode,
                orderCode,
                amount,
                attr(refundEl, "reference"),
                fastRefund
        );
    }

    public static WorldpayWpgCancelOrRefundRequest parseCancelOrRefundXml(String xml) {
        Element root = parseRoot(xml);
        String merchantCode = attr(root, "merchantCode");
        Element orderMod = requireChild(requireChild(root, "modify"), "orderModification");
        String orderCode = attr(orderMod, "orderCode");
        Element corEl = requireChild(orderMod, "cancelOrRefund");
        Element amountEl = firstChild(corEl, "amount");
        return new WorldpayWpgCancelOrRefundRequest(
                merchantCode,
                orderCode,
                amountEl != null ? parseAmount(amountEl) : null
        );
    }

    public static WorldpayWpgOrderInquiryRequest parseOrderInquiryXml(String xml) {
        Element root = parseRoot(xml);
        String merchantCode = attr(root, "merchantCode");
        Element inquiry = requireChild(root, "inquiry");
        Element orderInquiry = requireChild(inquiry, "orderInquiry");
        return new WorldpayWpgOrderInquiryRequest(merchantCode, attr(orderInquiry, "orderCode"));
    }

    public static String extractMaskedResponseXml(
            String pgId,
            CapturedWire capturedWire,
            List<String> sdkMaskedLogs
    ) {
        if (!"worldpaywpg".equals(pgId)) {
            return null;
        }
        if (capturedWire != null && StringUtils.hasText(capturedWire.rawResponseBody())) {
            String raw = capturedWire.rawResponseBody().trim();
            if (raw.startsWith("<")) {
                return prettyPrintXml(raw);
            }
        }
        if (sdkMaskedLogs != null) {
            for (int i = sdkMaskedLogs.size() - 1; i >= 0; i--) {
                String log = sdkMaskedLogs.get(i);
                int idx = log.indexOf("<paymentService");
                if (log.contains("<--") && idx >= 0) {
                    int declIdx = log.indexOf("<?xml");
                    String xmlPart = log.substring(declIdx >= 0 && declIdx < idx ? declIdx : idx).trim();
                    return prettyPrintXml(xmlPart);
                }
            }
        }
        return null;
    }

    public static String prettyPrintXml(String rawXml) {
        if (!StringUtils.hasText(rawXml)) {
            return rawXml;
        }
        try {
            Document doc = parseDocument(rawXml);
            stripWhitespaceTextNodes(doc.getDocumentElement());
            TransformerFactory tf = TransformerFactory.newInstance();
            tf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            Transformer transformer = tf.newTransformer();
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            StringWriter sw = new StringWriter();
            transformer.transform(new DOMSource(doc), new StreamResult(sw));
            String body = sw.toString().trim();
            StringBuilder sb = new StringBuilder();
            sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            if (rawXml.contains("<!DOCTYPE paymentService")) {
                sb.append(WPG_DOCTYPE).append('\n');
            }
            sb.append(body);
            return sb.toString();
        } catch (Exception ex) {
            return rawXml;
        }
    }

    private static void stripWhitespaceTextNodes(Node node) {
        if (node == null) {
            return;
        }
        NodeList children = node.getChildNodes();
        for (int i = children.getLength() - 1; i >= 0; i--) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.TEXT_NODE && !StringUtils.hasText(child.getTextContent())) {
                node.removeChild(child);
            } else if (child.getNodeType() == Node.ELEMENT_NODE) {
                stripWhitespaceTextNodes(child);
            }
        }
    }

    private static WorldpayWpgAmountInfo parseAmount(Element amountEl) {
        String currencyCode = attr(amountEl, "currencyCode");
        Integer exponent = intOrNull(attr(amountEl, "exponent"));
        Long value = longOrNull(attr(amountEl, "value"));
        String indicator = attr(amountEl, "debitCreditIndicator");
        return new WorldpayWpgAmountInfo(currencyCode, exponent, value, indicator);
    }

    private static Element findCardSslElement(Element paymentDetails) {
        NodeList nodes = paymentDetails.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE) {
                Element el = (Element) n;
                if (!NON_CARD_PAYMENT_DETAIL_TAGS.contains(el.getTagName())) {
                    return el;
                }
            }
        }
        return null;
    }

    private static WorldpayWpgCardDetails parseCardSsl(Element cardEl) {
        return new WorldpayWpgCardDetails(
                cardEl.getTagName(),
                childText(cardEl, "cardNumber"),
                parseExpiryDate(firstChild(cardEl, "expiryDate")),
                childText(cardEl, "cardHolderName"),
                childText(cardEl, "cvc"),
                parseCardAddress(firstChild(cardEl, "cardAddress"))
        );
    }

    private static WorldpayWpgTokenInstrument parseTokenSsl(Element tokenEl) {
        String tokenScope = attr(tokenEl, "tokenScope");
        String tokenId = childText(tokenEl, "paymentTokenID");
        WorldpayWpgExpiryDateInfo expiry = null;
        String holder = null;
        String cvc = null;
        WorldpayWpgAddressInfo addr = null;

        Element piEl = firstChild(tokenEl, "paymentInstrument");
        Element cdEl = piEl != null ? firstChild(piEl, "cardDetails") : null;
        if (cdEl != null) {
            expiry = parseExpiryDate(firstChild(cdEl, "expiryDate"));
            holder = childText(cdEl, "cardHolderName");
            cvc = childText(cdEl, "cvc");
            addr = parseCardAddress(firstChild(cdEl, "cardAddress"));
        }
        return new WorldpayWpgTokenInstrument(tokenScope, tokenId, cvc, expiry, holder, addr);
    }

    private static WorldpayWpgExpiryDateInfo parseExpiryDate(Element expiryEl) {
        if (expiryEl == null) {
            return null;
        }
        Element dateEl = firstChild(expiryEl, "date");
        if (dateEl == null) {
            return null;
        }
        return new WorldpayWpgExpiryDateInfo(
                intOrNull(attr(dateEl, "month")),
                intOrNull(attr(dateEl, "year"))
        );
    }

    private static WorldpayWpgAddressInfo parseCardAddress(Element cardAddrEl) {
        if (cardAddrEl == null) {
            return null;
        }
        Element addr = firstChild(cardAddrEl, "address");
        if (addr == null) {
            return null;
        }
        return new WorldpayWpgAddressInfo(
                childText(addr, "firstName"),
                childText(addr, "lastName"),
                childText(addr, "address1"),
                childText(addr, "address2"),
                childText(addr, "address3"),
                childText(addr, "postalCode"),
                childText(addr, "city"),
                childText(addr, "state"),
                childText(addr, "countryCode"),
                childText(addr, "telephoneNumber")
        );
    }

    private static WorldpayWpgSessionInfo parseSession(Element sessionEl) {
        if (sessionEl == null) {
            return null;
        }
        return new WorldpayWpgSessionInfo(
                attr(sessionEl, "shopperIPAddress"),
                attr(sessionEl, "id")
        );
    }

    private static WorldpayWpgStoredCredentialsInfo parseStoredCredentials(Element el) {
        if (el == null) {
            return null;
        }
        return new WorldpayWpgStoredCredentialsInfo(
                attr(el, "usage"),
                attr(el, "customerInitiatedReason"),
                attr(el, "merchantInitiatedReason"),
                childText(el, "schemeTransactionIdentifier")
        );
    }

    private static WorldpayWpgExternalThreeDsInfo parseExternalThreeDs(Element el) {
        if (el == null) {
            return null;
        }
        return new WorldpayWpgExternalThreeDsInfo(
                childText(el, "threeDSVersion"),
                childText(el, "dsTransactionId"),
                childText(el, "cavv"),
                childText(el, "eci")
        );
    }

    private static WorldpayWpgShopperInfo parseShopper(Element shopperEl) {
        if (shopperEl == null) {
            return null;
        }
        Element bEl = firstChild(shopperEl, "browser");
        WorldpayWpgBrowserInfo browser = null;
        if (bEl != null) {
            browser = new WorldpayWpgBrowserInfo(
                    childText(bEl, "acceptHeader"),
                    childText(bEl, "userAgentHeader"),
                    childText(bEl, "timeZone"),
                    childText(bEl, "browserLanguage"),
                    boolOrNull(childText(bEl, "browserJavaEnabled")),
                    boolOrNull(childText(bEl, "browserJavaScriptEnabled")),
                    childText(bEl, "browserColourDepth"),
                    intOrNull(childText(bEl, "browserScreenHeight")),
                    intOrNull(childText(bEl, "browserScreenWidth"))
            );
        }
        return new WorldpayWpgShopperInfo(
                childText(shopperEl, "shopperEmailAddress"),
                childText(shopperEl, "authenticatedShopperID"),
                browser
        );
    }

    private static WorldpayWpgCreateTokenOption parseCreateToken(Element el) {
        if (el == null) {
            return null;
        }
        return new WorldpayWpgCreateTokenOption(
                attr(el, "tokenScope"),
                childText(el, "tokenEventReference"),
                childText(el, "tokenReason")
        );
    }

    private static WorldpayWpgThreeDsFlexOption parseThreeDsFlex(Element el) {
        if (el == null) {
            return null;
        }
        return new WorldpayWpgThreeDsFlexOption(
                el.hasAttribute("dfReferenceId") ? el.getAttribute("dfReferenceId") : null,
                attr(el, "challengeWindowSize"),
                attr(el, "challengePreference")
        );
    }

    private static Element parseRoot(String xml) {
        Document doc = parseDocument(xml);
        Element root = doc.getDocumentElement();
        if (root == null || !"paymentService".equals(root.getTagName())) {
            throw new IllegalArgumentException("WPG 요청 XML 루트 요소는 <paymentService>여야 합니다.");
        }
        return root;
    }

    private static Document parseDocument(String xml) {
        if (!StringUtils.hasText(xml)) {
            throw new IllegalArgumentException("WPG 요청 XML이 비어 있습니다.");
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setEntityResolver((pub, sys) -> new InputSource(new StringReader("")));
            return builder.parse(new ByteArrayInputStream(xml.trim().getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalArgumentException("WPG XML 구문 파싱 실패: " + ex.getMessage(), ex);
        }
    }

    private static Element firstChild(Element parent, String tagName) {
        if (parent == null) {
            return null;
        }
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && tagName.equals(n.getNodeName())) {
                return (Element) n;
            }
        }
        return null;
    }

    private static Element requireChild(Element parent, String tagName) {
        Element el = firstChild(parent, tagName);
        if (el == null) {
            throw new IllegalArgumentException("필수 WPG XML 요소가 누락되었습니다: <" + tagName + ">");
        }
        return el;
    }

    private static String childText(Element parent, String tagName) {
        Element el = firstChild(parent, tagName);
        if (el == null) {
            return null;
        }
        String text = el.getTextContent();
        return StringUtils.hasText(text) ? text.trim() : null;
    }

    private static String attr(Element el, String name) {
        if (el == null || !el.hasAttribute(name)) {
            return null;
        }
        String val = el.getAttribute(name);
        return StringUtils.hasText(val) ? val.trim() : null;
    }

    private static Integer intOrNull(String raw) {
        return StringUtils.hasText(raw) ? Integer.valueOf(raw.trim()) : null;
    }

    private static Long longOrNull(String raw) {
        return StringUtils.hasText(raw) ? Long.valueOf(raw.trim()) : null;
    }

    private static Boolean boolOrNull(String raw) {
        return StringUtils.hasText(raw) ? Boolean.valueOf(raw.trim()) : null;
    }
}
