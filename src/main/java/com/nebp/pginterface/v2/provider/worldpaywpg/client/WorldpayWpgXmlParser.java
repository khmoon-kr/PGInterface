package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.provider.worldpaywpg.WorldpayWpgMasking;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgTransportException;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgModificationResponse;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgPaymentResponse;
import org.springframework.http.HttpStatusCode;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * 월드페이 WPG {@code <paymentService><reply>} 최상위 XML 응답을 XXE 없이 파싱해
 * 불변 응답 레코드({@link WorldpayWpgPaymentResponse}, {@link WorldpayWpgModificationResponse})로 변환하고,
 * {@code <error code="...">} 요소를 {@link WorldpayWpgApiException}으로 변환하는 내부 파서 클래스입니다.
 */
final class WorldpayWpgXmlParser {

    /**
     * 내부 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgXmlParser() {
    }

    /**
     * 결제 승인, 3DS 완료 또는 주문 조회 응답 XML 바이트 배열을 {@link WorldpayWpgPaymentResponse}로 파싱합니다.
     *
     * @param status HTTP 응답 상태 코드
     * @param bodyBytes 응답 XML 바이트 배열
     * @param machineCookie 응답 {@code Set-Cookie} 헤더에서 추출한 세션 쿠키(선택)
     * @param operation 실행 작업명(파싱 장애 시 예외 기록용)
     * @return 역직렬화된 {@link WorldpayWpgPaymentResponse}
     */
    static WorldpayWpgPaymentResponse parsePaymentResponse(
            HttpStatusCode status,
            byte[] bodyBytes,
            String machineCookie,
            String operation
    ) {
        Document doc = parseRequiredDocument(bodyBytes, operation);
        Element root = doc.getDocumentElement();
        String merchantCode = WorldpayWpgXmlSupport.attrOrNull(root, "merchantCode");
        Element reply = extractReplyAndCheckError(status, root);
        Element orderStatus = WorldpayWpgXmlSupport.firstChildElement(reply, "orderStatus");
        String orderCode = WorldpayWpgXmlSupport.attrOrNull(orderStatus, "orderCode");

        Element paymentEl = WorldpayWpgXmlSupport.firstChildElement(orderStatus, "payment");
        Element tokenEl = WorldpayWpgXmlSupport.firstChildElement(orderStatus, "token");
        return new WorldpayWpgPaymentResponse(
                merchantCode,
                orderCode,
                WorldpayWpgOrderStatusXmlParser.parsePaymentResult(paymentEl),
                WorldpayWpgOrderStatusXmlParser.parseTokenResult(tokenEl),
                WorldpayWpgOrderStatusXmlParser.parseChallengeDetails(orderStatus),
                machineCookie
        );
    }

    /**
     * 주문 변경({@code capture}, {@code cancel}, {@code refund}, {@code cancelOrRefund}) 응답 XML을
     * {@link WorldpayWpgModificationResponse}로 파싱합니다.
     *
     * @param status HTTP 응답 상태 코드
     * @param bodyBytes 응답 XML 바이트 배열
     * @param operation 실행 작업명
     * @return 역직렬화된 {@link WorldpayWpgModificationResponse}
     */
    static WorldpayWpgModificationResponse parseModificationResponse(
            HttpStatusCode status,
            byte[] bodyBytes,
            String operation
    ) {
        Document doc = parseRequiredDocument(bodyBytes, operation);
        Element root = doc.getDocumentElement();
        String merchantCode = WorldpayWpgXmlSupport.attrOrNull(root, "merchantCode");
        Element reply = extractReplyAndCheckError(status, root);
        Element okEl = WorldpayWpgXmlSupport.firstChildElement(reply, "ok");
        Element receivedEl = firstElementChild(okEl);
        String receivedType = (receivedEl != null) ? receivedEl.getNodeName() : null;
        String orderCode = WorldpayWpgXmlSupport.attrOrNull(receivedEl, "orderCode");
        Element amountEl = WorldpayWpgXmlSupport.firstChildElement(receivedEl, "amount");
        return new WorldpayWpgModificationResponse(
                merchantCode,
                orderCode,
                receivedType,
                WorldpayWpgOrderStatusXmlParser.parseAmount(amountEl)
        );
    }

    /**
     * HTTP 오류 응답 본문에 WPG XML {@code <error code="...">}가 포함되어 있는지 시도 파싱하여
     * 존재하면 {@link WorldpayWpgApiException}을 반환하고, 아니면 {@code null}을 반환합니다.
     *
     * @param status HTTP 오류 상태 코드
     * @param bodyBytes 응답 본문 바이트 배열
     * @return 추출된 {@link WorldpayWpgApiException} 또는 XML {@code <error>}가 아닐 경우 {@code null}
     */
    static WorldpayWpgApiException tryParseXmlError(HttpStatusCode status, byte[] bodyBytes) {
        if (bodyBytes == null || bodyBytes.length == 0) {
            return null;
        }
        try {
            Document doc = WorldpayWpgXmlSupport.parseXmlDocument(bodyBytes);
            extractReplyAndCheckError(status, doc.getDocumentElement());
            return null;
        } catch (WorldpayWpgApiException apiEx) {
            return apiEx;
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * 비어 있지 않은 XML 응답 바이트를 DOM {@link Document}로 파싱하며 손상된 응답은 전송 예외로 변환합니다.
     *
     * @param bodyBytes 응답 바이트 배열
     * @param operation 실행 작업명
     * @return 파싱된 {@link Document}
     */
    private static Document parseRequiredDocument(byte[] bodyBytes, String operation) {
        if (bodyBytes == null || bodyBytes.length == 0) {
            throw new WorldpayWpgTransportException(
                    operation,
                    "WorldpayWpg transport error during " + operation + ": empty XML response body",
                    null
            );
        }
        try {
            return WorldpayWpgXmlSupport.parseXmlDocument(bodyBytes);
        } catch (Exception ex) {
            throw new WorldpayWpgTransportException(
                    operation,
                    "WorldpayWpg transport error during " + operation + ": malformed XML response",
                    ex
            );
        }
    }

    /**
     * {@code <reply>} 및 {@code <reply><orderStatus>} 하위에 {@code <error>} 요소가 존재하는지 확인하여
     * 존재 시 즉시 {@link WorldpayWpgApiException}을 발생시킵니다.
     *
     * @param status HTTP 상태 코드
     * @param root 루트 {@code <paymentService>} 요소
     * @return 검증을 통과한 {@code <reply>} 요소
     */
    private static Element extractReplyAndCheckError(HttpStatusCode status, Element root) {
        Element reply = WorldpayWpgXmlSupport.firstChildElement(root, "reply");
        if (reply == null) {
            throw new WorldpayWpgApiException(status, "INVALID_XML_REPLY", "Missing <reply> element in WPG response");
        }
        Element directError = WorldpayWpgXmlSupport.firstChildElement(reply, "error");
        if (directError != null) {
            throw buildApiException(status, directError, null);
        }
        Element orderStatus = WorldpayWpgXmlSupport.firstChildElement(reply, "orderStatus");
        Element orderError = WorldpayWpgXmlSupport.firstChildElement(orderStatus, "error");
        if (orderError != null) {
            throw buildApiException(status, orderError, WorldpayWpgXmlSupport.attrOrNull(orderStatus, "orderCode"));
        }
        return reply;
    }

    /**
     * {@code <error code="...">} 요소에서 에러 코드와 마스킹된 메시지를 추출해 예외를 생성합니다.
     *
     * @param status HTTP 상태 코드
     * @param errorEl {@code <error>} DOM 요소
     * @param orderCode 주문 코드(선택)
     * @return 생성된 {@link WorldpayWpgApiException}
     */
    private static WorldpayWpgApiException buildApiException(
            HttpStatusCode status,
            Element errorEl,
            String orderCode
    ) {
        String code = WorldpayWpgXmlSupport.attrOrNull(errorEl, "code");
        String safeCode = StringUtils.hasText(code) ? code : ("HTTP_" + status.value());
        String rawMessage = errorEl.getTextContent();
        String maskedMessage = WorldpayWpgMasking.MASKER.maskFreeText(
                rawMessage != null ? rawMessage.trim() : "");
        return new WorldpayWpgApiException(status, safeCode, maskedMessage, orderCode);
    }

    /**
     * 부모 요소의 첫 번째 직계 {@link Element} 자식을 반환합니다.
     *
     * @param parent 부모 요소
     * @return 첫 직계 자식 {@link Element}(없으면 {@code null})
     */
    private static Element firstElementChild(Element parent) {
        if (parent == null) {
            return null;
        }
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node.getNodeType() == Node.ELEMENT_NODE) {
                return (Element) node;
            }
        }
        return null;
    }
}
