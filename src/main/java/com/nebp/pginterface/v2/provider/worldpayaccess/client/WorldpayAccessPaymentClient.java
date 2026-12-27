package com.nebp.pginterface.v2.provider.worldpayaccess.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessTransportException;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessThreeDsDeviceDataRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessPaymentResponse;
import java.util.Objects;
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
 * <p>승인 이후의 상태 조회·매입·취소·환불·역거래·증액 승인은 {@link WorldpayAccessManagementClient}로
 * 분리되어 있으며, 3DS 후속 액션 링크는 {@link ActionUriValidator}로 허용 Origin·HTTPS 도메인을
 * 검증한 뒤 {@code RestClient.uri(URI)}로 호출해 퍼센트 이중 인코딩과 SSRF를 차단합니다.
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

    /**
     * 월드페이 엑세스 전용 {@link RestClient}, 연결 설정 프로퍼티 및 오류 역직렬화용 {@link ObjectMapper}를
     * 주입받아 결제 클라이언트를 초기화합니다.
     *
     * @param restClient {@code worldpayAccessRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 월드페이 엑세스 기본 URL·버전 프로퍼티
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     */
    public WorldpayAccessPaymentClient(
            @Qualifier("worldpayAccessRestClient") RestClient restClient,
            WorldpayAccessProperties properties,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 카드 결제 승인(일반 PAN, Checkout 세션, 저장된 Worldpay 토큰, CIT 토큰 발급, MIT 정기 과금 포함)을
     * 요청하기 위해 {@code POST /api/payments}를 호출합니다.
     *
     * <p>Integrated 3DS가 활성화된 거래는 {@code outcome}이 {@code "3dsDeviceDataRequired"}로 반환될 수
     * 있으며, 상위 애플리케이션은 응답의 {@code _actions.supply3dsDeviceData.href}를 보관했다가
     * 브라우저 DDC 완료 후 {@link #supply3dsDeviceData}로 전달합니다.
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
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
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
     * <p>무마찰(Frictionless) 인증 시 즉시 {@code "authorized"}(또는 {@code "sentForSettlement"})가
     * 반환되며, 추가 본인 확인이 필요한 경우 {@code "3dsChallenged"}와
     * {@code _actions.complete3dsChallenge.href}가 반환됩니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param supply3dsDeviceDataHref 이전 응답에서 수신한 {@code supply3dsDeviceData} 원문 {@code href}
     * @param request DDC 수집 참조 식별자를 담은 요청 DTO(DDC 실패 시 {@link WorldpayAccessThreeDsDeviceDataRequest#empty()})
     * @return 3DS 인증 진행 결과 {@link WorldpayAccessPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code supply3dsDeviceDataHref}가 비어 있거나 허용되지 않은 Origin/경로인 경우
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/3ds-actions">Worldpay Access - Supply 3DS Device Data (POST /api/payments/{linkData}/3dsDeviceData)</a>
     * @see <a href="https://docs.worldpay.com/access/products/payments/enable-features/3ds-authentication/integrated-3ds">Worldpay Access - Integrated 3DS Device Data Collection</a>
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
                properties.baseUrl(),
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
     * @see <a href="https://docs.worldpay.com/access/products/payments/enable-features/3ds-authentication/integrated-3ds">Worldpay Access - Integrated 3DS Challenge and Verification</a>
     */
    public WorldpayAccessPaymentResponse complete3dsChallenge(
            BasicAuth auth,
            String complete3dsChallengeHref
    ) {
        return WorldpayAccessClientSupport.postEmptyAction(
                restClient,
                auth,
                complete3dsChallengeHref,
                properties.baseUrl(),
                "complete3dsChallengeHref",
                "complete3dsChallenge",
                objectMapper,
                WorldpayAccessPaymentResponse.class
        );
    }
}
