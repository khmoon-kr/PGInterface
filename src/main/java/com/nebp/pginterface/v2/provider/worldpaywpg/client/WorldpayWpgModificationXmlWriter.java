package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelOrRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCaptureRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgOrderInquiryRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgRefundRequest;
import java.util.Objects;

/**
 * 월드페이 WPG 주문 변경({@code capture}, {@code cancel}, {@code refund}, {@code cancelOrRefund}) 및
 * 단건 주문 조회({@code orderInquiry}) 요청 레코드를 {@code paymentService} v1.4 XML로 직렬화하는
 * 내부 작성기 클래스입니다.
 */
final class WorldpayWpgModificationXmlWriter {

    /**
     * 내부 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgModificationXmlWriter() {
    }

    /**
     * 매입 요청을 {@code <modify><orderModification><capture>...</capture></orderModification></modify>}
     * XML로 직렬화합니다.
     *
     * @param request 매입 요청 레코드(필수)
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String toCaptureXml(WorldpayWpgCaptureRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return writeModifyDocument(request.merchantCode(), request.orderCode(), writer -> {
            writer.writeStartElement("capture");
            WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "reference", request.reference());
            if (request.sequenceNumber() != null) {
                writer.writeAttribute("sequenceNumber", String.valueOf(request.sequenceNumber()));
            }
            if (request.totalCount() != null) {
                writer.writeAttribute("totalCount", String.valueOf(request.totalCount()));
            }
            WorldpayWpgXmlSupport.writeAmount(writer, request.amount());
            writer.writeEndElement();
        });
    }

    /**
     * 승인 취소 요청을 전액({@code <cancel/>}) 또는 부분({@code <cancel><amount .../></cancel>})
     * XML로 직렬화합니다.
     *
     * @param request 승인 취소 요청 레코드(필수)
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String toCancelXml(WorldpayWpgCancelRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return writeModifyDocument(request.merchantCode(), request.orderCode(), writer -> {
            if (request.partialAmount() == null) {
                writer.writeEmptyElement("cancel");
            } else {
                writer.writeStartElement("cancel");
                WorldpayWpgXmlSupport.writeAmount(writer, request.partialAmount());
                writer.writeEndElement();
            }
        });
    }

    /**
     * 환불 요청을 {@code <modify><orderModification><refund>...</refund></orderModification></modify>}
     * XML로 직렬화합니다.
     *
     * @param request 환불 요청 레코드(필수)
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String toRefundXml(WorldpayWpgRefundRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return writeModifyDocument(request.merchantCode(), request.orderCode(), writer -> {
            writer.writeStartElement("refund");
            WorldpayWpgXmlSupport.writeAttrIfHasText(writer, "reference", request.reference());
            if (Boolean.TRUE.equals(request.fastRefund())) {
                writer.writeAttribute("fastRefund", "true");
            }
            WorldpayWpgXmlSupport.writeAmount(writer, request.amount());
            writer.writeEndElement();
        });
    }

    /**
     * 취소 또는 환불 요청을 전액({@code <cancelOrRefund/>}) 또는 부분
     * ({@code <cancelOrRefund><amount .../></cancelOrRefund>}) XML로 직렬화합니다.
     *
     * @param request 취소·환불 요청 레코드(필수)
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String toCancelOrRefundXml(WorldpayWpgCancelOrRefundRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return writeModifyDocument(request.merchantCode(), request.orderCode(), writer -> {
            if (request.partialAmount() == null) {
                writer.writeEmptyElement("cancelOrRefund");
            } else {
                writer.writeStartElement("cancelOrRefund");
                WorldpayWpgXmlSupport.writeAmount(writer, request.partialAmount());
                writer.writeEndElement();
            }
        });
    }

    /**
     * 주문 단건 조회 요청을 {@code <inquiry><orderInquiry orderCode="..."/></inquiry>} XML로 직렬화합니다.
     *
     * @param request 주문 조회 요청 레코드(필수)
     * @return 직렬화된 UTF-8 XML 문자열
     */
    static String toOrderInquiryXml(WorldpayWpgOrderInquiryRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String orderCode = WorldpayWpgXmlSupport.requireText(request.orderCode(), "orderCode");
        return WorldpayWpgXmlSupport.writeDocument(request.merchantCode(), writer -> {
            writer.writeStartElement("inquiry");
            writer.writeEmptyElement("orderInquiry");
            writer.writeAttribute("orderCode", orderCode);
            writer.writeEndElement();
        });
    }

    /**
     * 공통 {@code <modify><orderModification orderCode="...">...</orderModification></modify>}
     * 래퍼 문서를 작성합니다.
     *
     * @param merchantCode 가맹점 코드
     * @param orderCode 대상 주문 코드
     * @param actionWriter 변경 액션 자식 요소 작성 콜백
     * @return 직렬화된 UTF-8 XML 문자열
     */
    private static String writeModifyDocument(
            String merchantCode,
            String orderCode,
            WorldpayWpgXmlSupport.XmlBodyWriter actionWriter
    ) {
        String safeOrderCode = WorldpayWpgXmlSupport.requireText(orderCode, "orderCode");
        return WorldpayWpgXmlSupport.writeDocument(merchantCode, writer -> {
            writer.writeStartElement("modify");
            writer.writeStartElement("orderModification");
            writer.writeAttribute("orderCode", safeOrderCode);
            actionWriter.write(writer);
            writer.writeEndElement();
            writer.writeEndElement();
        });
    }
}
