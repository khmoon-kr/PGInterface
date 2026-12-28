package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgProperties;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code worldpayWpgRestClient}를 사용해 월드페이 WPG(Worldwide Payment Gateway)
 * XML Direct API의 주문 변경({@code <modify>}: 매입·승인취소·환불·자동 취소/환불) 및
 * 주문 상태 단건 조회({@code <inquiry><orderInquiry>})를 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>운영({@code https://secure.worldpay.com})과 샌드박스({@code https://secure-test.worldpay.com})
 * 엔드포인트가 분리되어 있으므로 {@link #forEnvironment(EndpointEnvironment)} 또는
 * {@link #withBaseUrl(String)}로 하부 커넥션 풀을 공유하면서 스토어·호출별로 대상 환경을 전환할 수 있습니다.
 *
 * @see <a href="https://docs.worldpay.com/apis/wpg/manage/modificationrequests">Worldpay WPG - Order Modification Requests</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/manage/inquiryrequests">Worldpay WPG - Inquiry Requests</a>
 */
@Component
public class WorldpayWpgModificationClient {

    private final RestClient restClient;
    private final WorldpayWpgProperties properties;
    private final String baseUrlOverride;

    /**
     * 기본 WPG 프로퍼티({@link WorldpayWpgProperties#defaults()})를 사용해 사후관리 클라이언트를 초기화합니다.
     *
     * @param restClient 전용 기반 {@link RestClient}
     */
    public WorldpayWpgModificationClient(RestClient restClient) {
        this(restClient, WorldpayWpgProperties.defaults(), null);
    }

    /**
     * 월드페이 WPG 전용 XML {@link RestClient}와 프로퍼티를 주입받아 사후관리·조회 클라이언트를 초기화합니다.
     *
     * @param restClient {@code worldpayWpgRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 월드페이 WPG 운영·샌드박스 URL 및 타임아웃 프로퍼티
     */
    @Autowired
    public WorldpayWpgModificationClient(
            @Qualifier("worldpayWpgRestClient") RestClient restClient,
            WorldpayWpgProperties properties
    ) {
        this(restClient, properties, null);
    }

    /**
     * 검증된 대상 {@code baseUrlOverride}가 바인딩된 불변 클라이언트 뷰를 생성하는 내부 생성자입니다.
     *
     * @param restClient 기반 {@link RestClient}
     * @param properties 월드페이 WPG 프로퍼티
     * @param baseUrlOverride 요청 단위 Base URL 오버라이드({@code null}이면 기본 URL 사용)
     */
    private WorldpayWpgModificationClient(
            RestClient restClient,
            WorldpayWpgProperties properties,
            String baseUrlOverride
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
        this.baseUrlOverride = baseUrlOverride;
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 지정한 {@link EndpointEnvironment}(운영 {@code LIVE} 또는
     * 샌드박스 {@code SANDBOX}) 엔드포인트로 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param environment 호출할 대상 엔드포인트 환경({@link EndpointEnvironment#LIVE} 또는 {@link EndpointEnvironment#SANDBOX})
     * @return 대상 환경 URL이 바인딩된 {@link WorldpayWpgModificationClient} 뷰
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Environments (Live &amp; Secure-Test)</a>
     */
    public WorldpayWpgModificationClient forEnvironment(EndpointEnvironment environment) {
        return new WorldpayWpgModificationClient(restClient, properties, properties.resolveBaseUrl(environment));
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 WPG Base URL로 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 {@code *.worldpay.com} 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link WorldpayWpgModificationClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/manage/modificationrequests">Worldpay WPG - Order Modification Requests</a>
     */
    public WorldpayWpgModificationClient withBaseUrl(String baseUrlOverride) {
        String validated = WorldpayWpgClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new WorldpayWpgModificationClient(restClient, properties, validated);
    }

    /**
     * 승인 완료({@code AUTHORISED}) 주문에 대해 전액 또는 부분 매입을 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 매입 요청 레코드
     * @return 매입 접수 결과 {@link WorldpayWpgModificationResponse}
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
        return WorldpayWpgClientSupport.postModificationXml(
                restClient, auth, baseUrlOverride, xmlPayload, "capture");
    }

    /**
     * 매입 전 승인({@code AUTHORISED}) 주문에 대해 전액 또는 부분 승인 취소를 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 승인 취소 요청 레코드
     * @return 취소 접수 결과 {@link WorldpayWpgModificationResponse}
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
        return WorldpayWpgClientSupport.postModificationXml(
                restClient, auth, baseUrlOverride, xmlPayload, "cancel");
    }

    /**
     * 매입 완료({@code CAPTURED}) 주문에 대해 전액 또는 부분 환불을 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 환불 요청 레코드
     * @return 환불 접수 결과 {@link WorldpayWpgModificationResponse}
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
        return WorldpayWpgClientSupport.postModificationXml(
                restClient, auth, baseUrlOverride, xmlPayload, "refund");
    }

    /**
     * 주문의 현재 상태에 따라 승인 상태이면 취소로, 매입 상태이면 환불로 자동 처리하는
     * {@code <cancelOrRefund>}를 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 취소·환불 요청 레코드
     * @return 접수 결과 {@link WorldpayWpgModificationResponse}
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
        return WorldpayWpgClientSupport.postModificationXml(
                restClient, auth, baseUrlOverride, xmlPayload, "cancelOrRefund");
    }

    /**
     * 지정된 {@code orderCode}의 현재 결제 상태를 조회하기 위해 {@code <orderInquiry>}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 주문 단건 조회 요청 레코드
     * @return 조회된 주문 상태 {@link WorldpayWpgPaymentResponse}
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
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
                restClient, auth, baseUrlOverride, xmlPayload, null, null, "inquireOrder");
    }
}
