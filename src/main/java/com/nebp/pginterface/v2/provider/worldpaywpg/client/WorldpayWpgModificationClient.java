package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgTransportException;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelOrRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCaptureRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgOrderInquiryRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgModificationResponse;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgPaymentResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code worldpayWpgRestClient}를 사용해 월드페이 WPG(Worldwide Payment Gateway)
 * XML Direct API의 주문 변경({@code <modify>}: 매입·승인취소·환불·자동 취소/환불) 및
 * 주문 상태 단건 조회({@code <inquiry><orderInquiry>})를 호출하는 클라이언트 컴포넌트입니다.
 *
 * @see <a href="https://docs.worldpay.com/apis/wpg/manage/modificationrequests">Worldpay WPG - Order Modification Requests</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/manage/inquiryrequests">Worldpay WPG - Inquiry Requests</a>
 */
@Component
public class WorldpayWpgModificationClient {

    private final RestClient restClient;

    /**
     * 월드페이 WPG 전용 XML {@link RestClient}를 주입받아 사후관리·조회 클라이언트를 초기화합니다.
     *
     * @param restClient {@code worldpayWpgRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     */
    public WorldpayWpgModificationClient(
            @Qualifier("worldpayWpgRestClient") RestClient restClient
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
    }

    /**
     * 승인 완료({@code AUTHORISED}) 주문에 대해 전액 또는 부분 매입
     * ({@code <modify><orderModification><capture>})을 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 매입 요청 레코드
     * @return 매입 접수 결과({@code receivedType == "captureReceived"}) {@link WorldpayWpgModificationResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/manage/modificationrequests">Worldpay WPG - Capture Modification Request</a>
     */
    public WorldpayWpgModificationResponse capture(
            BasicAuth auth,
            WorldpayWpgCaptureRequest request
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgModificationXmlWriter.toCaptureXml(request);
        return WorldpayWpgClientSupport.postModificationXml(restClient, auth, xmlPayload, "capture");
    }

    /**
     * 매입 전 승인({@code AUTHORISED}) 주문에 대해 전액 또는 부분 승인 취소
     * ({@code <modify><orderModification><cancel>})를 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 승인 취소 요청 레코드
     * @return 취소 접수 결과({@code receivedType == "cancelReceived"}) {@link WorldpayWpgModificationResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/manage/modificationrequests">Worldpay WPG - Cancel Modification Request</a>
     */
    public WorldpayWpgModificationResponse cancel(
            BasicAuth auth,
            WorldpayWpgCancelRequest request
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgModificationXmlWriter.toCancelXml(request);
        return WorldpayWpgClientSupport.postModificationXml(restClient, auth, xmlPayload, "cancel");
    }

    /**
     * 매입 완료({@code CAPTURED}) 주문에 대해 전액 또는 부분 환불
     * ({@code <modify><orderModification><refund>})을 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 환불 요청 레코드
     * @return 환불 접수 결과({@code receivedType == "refundReceived"}) {@link WorldpayWpgModificationResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/manage/modificationrequests">Worldpay WPG - Refund Modification Request</a>
     */
    public WorldpayWpgModificationResponse refund(
            BasicAuth auth,
            WorldpayWpgRefundRequest request
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgModificationXmlWriter.toRefundXml(request);
        return WorldpayWpgClientSupport.postModificationXml(restClient, auth, xmlPayload, "refund");
    }

    /**
     * 주문의 현재 상태에 따라 승인 상태이면 취소로, 매입 상태이면 환불로 자동 처리하는
     * {@code <modify><orderModification><cancelOrRefund>}를 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 취소·환불 요청 레코드
     * @return 접수 결과({@code receivedType == "voidReceived"}) {@link WorldpayWpgModificationResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/manage/modificationrequests">Worldpay WPG - Cancel or Refund Modification Request</a>
     */
    public WorldpayWpgModificationResponse cancelOrRefund(
            BasicAuth auth,
            WorldpayWpgCancelOrRefundRequest request
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgModificationXmlWriter.toCancelOrRefundXml(request);
        return WorldpayWpgClientSupport.postModificationXml(restClient, auth, xmlPayload, "cancelOrRefund");
    }

    /**
     * 지정된 {@code orderCode}의 현재 결제 상태({@code <lastEvent>})를 조회하기 위해
     * {@code <inquiry><orderInquiry orderCode="..."/></inquiry>}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 주문 단건 조회 요청 레코드
     * @return 조회된 주문 상태 {@link WorldpayWpgPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 주문 미존재 등 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/manage/inquiryrequests">Worldpay WPG - Order Inquiry Requests</a>
     */
    public WorldpayWpgPaymentResponse inquireOrder(
            BasicAuth auth,
            WorldpayWpgOrderInquiryRequest request
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgModificationXmlWriter.toOrderInquiryXml(request);
        return WorldpayWpgClientSupport.postPaymentXml(
                restClient, auth, xmlPayload, null, null, "inquireOrder");
    }
}
