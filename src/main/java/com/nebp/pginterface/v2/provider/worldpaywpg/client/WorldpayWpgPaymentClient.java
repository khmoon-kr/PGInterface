package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgProperties;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgTransportException;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgThreeDsCompleteRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgPaymentResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code worldpayWpgRestClient}를 사용해 월드페이 WPG(Worldwide Payment Gateway)
 * XML Direct API({@code POST /jsp/merchant/xml/paymentService.jsp})의 카드 승인,
 * 토큰 동시 발급, 저장 토큰 CIT/MIT 과금 및 3DS Challenge 2차 완료를 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>운영({@code https://secure.worldpay.com})과 샌드박스({@code https://secure-test.worldpay.com})
 * 엔드포인트가 분리되어 있으므로 {@link #forEnvironment(EndpointEnvironment)} 또는
 * {@link #withBaseUrl(String)}로 하부 커넥션 풀을 공유하면서 스토어·호출별로 대상 환경을 전환할 수 있습니다.
 *
 * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Quick Start (Direct XML Integration)</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/3ds2">Worldpay WPG - 3DS Flex (Direct)</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/tokenisation/createshoppertokens">Worldpay WPG - Create Shopper Tokens</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/tokenisation/usetokens">Worldpay WPG - Use Tokens</a>
 */
@Component
public class WorldpayWpgPaymentClient {

    private final RestClient restClient;
    private final WorldpayWpgProperties properties;
    private final String baseUrlOverride;

    /**
     * 기본 WPG 프로퍼티({@link WorldpayWpgProperties#defaults()})를 사용해 결제 클라이언트를 초기화합니다.
     *
     * @param restClient 전용 기반 {@link RestClient}
     */
    public WorldpayWpgPaymentClient(RestClient restClient) {
        this(restClient, WorldpayWpgProperties.defaults(), null);
    }

    /**
     * 월드페이 WPG 전용 XML {@link RestClient}와 프로퍼티를 주입받아 결제 클라이언트를 초기화합니다.
     *
     * @param restClient {@code worldpayWpgRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 월드페이 WPG 운영·샌드박스 URL 및 타임아웃 프로퍼티
     */
    @Autowired
    public WorldpayWpgPaymentClient(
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
    private WorldpayWpgPaymentClient(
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
     * @return 대상 환경 URL이 바인딩된 {@link WorldpayWpgPaymentClient} 뷰
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Environments (Live &amp; Secure-Test)</a>
     */
    public WorldpayWpgPaymentClient forEnvironment(EndpointEnvironment environment) {
        return new WorldpayWpgPaymentClient(restClient, properties, properties.resolveBaseUrl(environment));
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 WPG Base URL로 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 {@code *.worldpay.com} 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link WorldpayWpgPaymentClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Direct XML Integration</a>
     */
    public WorldpayWpgPaymentClient withBaseUrl(String baseUrlOverride) {
        String validated = WorldpayWpgClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new WorldpayWpgPaymentClient(restClient, properties, validated);
    }

    /**
     * 원문 카드({@code <CARD-SSL>}) 또는 저장된 토큰({@code <TOKEN-SSL>})으로 Direct 결제 승인을
     * 요청합니다(멱등 키 헤더 미전송 기본 오버로드).
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 결제 승인 요청 레코드
     * @return 승인 결과, 발급 토큰 또는 3DS Challenge 상세 및 {@code machineCookie}를 담은 {@link WorldpayWpgPaymentResponse}
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Direct Payment Requests</a>
     * @see <a href="https://docs.worldpay.com/apis/wpg/industryschemeextras/storedcredentials">Worldpay WPG - Stored Credentials (CIT &amp; MIT)</a>
     */
    public WorldpayWpgPaymentResponse authorize(
            BasicAuth auth,
            WorldpayWpgPaymentRequest request
    ) {
        return authorize(auth, request, null);
    }

    /**
     * 선택적 {@code Idempotency-Key} 헤더와 함께 Direct 카드·토큰 결제 승인을 요청합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 결제 승인 요청 레코드
     * @param idempotencyKey WPG 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 승인 결과 또는 3DS Challenge 정보를 담은 {@link WorldpayWpgPaymentResponse}
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Direct Payment Requests</a>
     * @see <a href="https://docs.worldpay.com/apis/wpg/troubleshoot/idempotencyerrors">Worldpay WPG - Idempotency</a>
     */
    public WorldpayWpgPaymentResponse authorize(
            BasicAuth auth,
            WorldpayWpgPaymentRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgPaymentXmlWriter.toSubmitPaymentXml(request);
        return WorldpayWpgClientSupport.postPaymentXml(
                restClient, auth, baseUrlOverride, xmlPayload, null, idempotencyKey, "authorize");
    }

    /**
     * 고객이 3DS Challenge 인증을 완료한 뒤, 최초 승인 응답에서 수신한 {@code machine} 세션 쿠키와
     * 동일한 {@code orderCode}·{@code sessionId}를 전송해 최종 승인을 완료합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 3DS2({@code <completedAuthentication/>}) 또는 3DS1({@code <paResponse>}) 완료 요청 레코드
     * @param machineCookie 최초 챌린지 응답의 {@code Set-Cookie}에서 추출한 {@code machine=...} 쿠키 헤더 값(선택)
     * @return 최종 승인 결과 {@link WorldpayWpgPaymentResponse}
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/3ds2">Worldpay WPG - 3DS Flex Second Payment Request</a>
     */
    public WorldpayWpgPaymentResponse completeThreeDs(
            BasicAuth auth,
            WorldpayWpgThreeDsCompleteRequest request,
            String machineCookie
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgPaymentXmlWriter.toThreeDsCompleteXml(request);
        return WorldpayWpgClientSupport.postPaymentXml(
                restClient, auth, baseUrlOverride, xmlPayload, machineCookie, null, "completeThreeDs");
    }
}
