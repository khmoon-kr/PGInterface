package com.nebp.pginterface.v2.provider.worldpayaccess.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessTransportException;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessThreeDsDeviceDataRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessPaymentResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code worldpayAccessRestClient}를 사용해 월드페이 엑세스(Worldpay Access)
 * Payments API({@code WP-Api-Version: 2024-06-01})의 카드 결제 생성(단건·토큰 발급·CIT/MIT 재결제) 및
 * Integrated 3DS 후속 인증({@code supply3dsDeviceData}, {@code complete3dsChallenge})을
 * 1:1로 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>운영({@code https://access.worldpay.com})과 샌드박스({@code https://try.access.worldpay.com})
 * 엔드포인트가 분리되어 있으므로 {@link #forEnvironment(EndpointEnvironment)} 또는
 * {@link #withBaseUrl(String)}를 통해 하부 커넥션 풀을 공유하면서 스토어·호출별로 대상 환경을 전환할 수 있습니다.
 *
 * @see <a href="https://docs.worldpay.com/access/products/payments/openapi">Worldpay Access - Payments API (2024-06-01)</a>
 * @see <a href="https://docs.worldpay.com/access/products/payments/enable-features/3ds-authentication/integrated-3ds">Worldpay Access - Integrated 3DS Authentication</a>
 * @see <a href="https://docs.worldpay.com/access/products/reference/api-principles">Worldpay Access - API Principles</a>
 */
@Component
public class WorldpayAccessPaymentClient {

    private final RestClient restClient;
    private final WorldpayAccessProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;

    /**
     * 월드페이 엑세스 전용 {@link RestClient}, 연결 설정 프로퍼티 및 오류 역직렬화용 {@link ObjectMapper}를
     * 주입받아 결제 클라이언트를 초기화합니다.
     *
     * @param restClient {@code worldpayAccessRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 월드페이 엑세스 운영·샌드박스 URL·버전 프로퍼티
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     */
    @Autowired
    public WorldpayAccessPaymentClient(
            @Qualifier("worldpayAccessRestClient") RestClient restClient,
            WorldpayAccessProperties properties,
            ObjectMapper objectMapper
    ) {
        this(restClient, properties, objectMapper, null);
    }

    /**
     * 검증된 대상 {@code baseUrlOverride}가 바인딩된 불변 클라이언트 뷰를 생성하는 내부 생성자입니다.
     *
     * @param restClient 기반 {@link RestClient}
     * @param properties 월드페이 엑세스 프로퍼티
     * @param objectMapper 오류 파싱용 {@link ObjectMapper}
     * @param baseUrlOverride 요청 단위 Base URL 오버라이드({@code null}이면 프로퍼티 활성 URL 사용)
     */
    private WorldpayAccessPaymentClient(
            RestClient restClient,
            WorldpayAccessProperties properties,
            ObjectMapper objectMapper,
            String baseUrlOverride
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.baseUrlOverride = baseUrlOverride;
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 지정한 {@link EndpointEnvironment}(운영 {@code LIVE} 또는
     * 샌드박스 {@code SANDBOX}) 엔드포인트로 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param environment 호출할 대상 엔드포인트 환경({@link EndpointEnvironment#LIVE} 또는 {@link EndpointEnvironment#SANDBOX})
     * @return 대상 환경 URL이 바인딩된 {@link WorldpayAccessPaymentClient} 뷰
     * @see <a href="https://docs.worldpay.com/access/products/reference/api-principles">Worldpay Access - Environments (Try &amp; Live)</a>
     */
    public WorldpayAccessPaymentClient forEnvironment(EndpointEnvironment environment) {
        String targetUrl = properties.resolveBaseUrl(environment);
        return new WorldpayAccessPaymentClient(
                restClient,
                properties.withEnvironment(environment),
                objectMapper,
                targetUrl
        );
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 월드페이 엑세스 Base URL로 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 {@code *.access.worldpay.com} 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link WorldpayAccessPaymentClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://docs.worldpay.com/access/products/reference/api-principles">Worldpay Access - API Principles</a>
     */
    public WorldpayAccessPaymentClient withBaseUrl(String baseUrlOverride) {
        String validated = WorldpayAccessClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new WorldpayAccessPaymentClient(restClient, properties, objectMapper, validated);
    }

    /**
     * 카드 결제 승인(일반 PAN, Checkout 세션, 저장된 Worldpay 토큰, CIT 토큰 발급, MIT 정기 과금 포함)을
     * 요청하기 위해 {@code POST /api/payments}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param request 결제 생성 요청 DTO
     * @return 결제 처리 결과 및 HATEOAS 링크가 포함된 {@link WorldpayAccessPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/payment/payment">Worldpay Access - Payment Request (POST /api/payments)</a>
     * @see <a href="https://docs.worldpay.com/access/products/payments/store-a-card">Worldpay Access - Card Payment and Store a Card</a>
     * @see <a href="https://docs.worldpay.com/access/products/payments/recurring-subsequent">Worldpay Access - Subsequent Recurring Payment</a>
     */
    public WorldpayAccessPaymentResponse createPayment(
            BasicAuth auth,
            WorldpayAccessPaymentRequest request
    ) {
        RestClient authenticatedClient = WorldpayAccessClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        Objects.requireNonNull(request, "request must not be null");
        return WorldpayAccessClientSupport.execute("createPayment", () -> authenticatedClient.post()
                .uri("/api/payments")
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, WorldpayAccessClientSupport.errorHandler(objectMapper))
                .body(WorldpayAccessPaymentResponse.class));
    }

    /**
     * Integrated 3DS의 DDC(Device Data Collection) 완료 후 이전 응답에서 반환된
     * {@code _actions.supply3dsDeviceData.href} HATEOAS 링크로 {@code collectionReference}를 제출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param supply3dsDeviceDataHref 이전 응답에서 수신한 {@code supply3dsDeviceData} 원문 {@code href}
     * @param request DDC 수집 참조 식별자를 담은 요청 DTO
     * @return 3DS 인증 진행 결과 {@link WorldpayAccessPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code supply3dsDeviceDataHref}가 비어 있거나 허용되지 않은 Origin/경로인 경우
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/3ds-actions">Worldpay Access - Supply 3DS Device Data (POST /api/payments/{linkData}/3dsDeviceData)</a>
     */
    public WorldpayAccessPaymentResponse supply3dsDeviceData(
            BasicAuth auth,
            String supply3dsDeviceDataHref,
            WorldpayAccessThreeDsDeviceDataRequest request
    ) {
        return WorldpayAccessClientSupport.postJsonAction(
                restClient,
                auth,
                supply3dsDeviceDataHref,
                effectiveBaseUrl(),
                properties,
                "supply3dsDeviceDataHref",
                request,
                "supply3dsDeviceData",
                objectMapper,
                WorldpayAccessPaymentResponse.class
        );
    }

    /**
     * 고객이 카드사 3DS Challenge 인증 화면을 완료한 뒤 이전 응답에서 반환된
     * {@code _actions.complete3dsChallenge.href} HATEOAS 링크를 본문 없이 호출해 결제를 최종 재개합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param complete3dsChallengeHref 이전 응답에서 수신한 {@code complete3dsChallenge} 원문 {@code href}
     * @return 챌린지 검증 후 최종 승인 결과 {@link WorldpayAccessPaymentResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code complete3dsChallengeHref}가 비어 있거나 허용되지 않은 Origin/경로인 경우
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/3ds-actions">Worldpay Access - Continue Payment After 3DS Challenge (POST /api/payments/{linkData}/3dsChallenges)</a>
     */
    public WorldpayAccessPaymentResponse complete3dsChallenge(
            BasicAuth auth,
            String complete3dsChallengeHref
    ) {
        return WorldpayAccessClientSupport.postEmptyAction(
                restClient,
                auth,
                complete3dsChallengeHref,
                effectiveBaseUrl(),
                properties,
                "complete3dsChallengeHref",
                "complete3dsChallenge",
                objectMapper,
                WorldpayAccessPaymentResponse.class
        );
    }

    /**
     * 현재 뷰에 적용된 유효 기준 Base URL을 반환합니다.
     *
     * @return 오버라이드 URL 또는 프로퍼티 활성 URL
     */
    private String effectiveBaseUrl() {
        return (baseUrlOverride != null) ? baseUrlOverride : properties.activeBaseUrl();
    }
}
