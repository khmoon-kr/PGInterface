package com.nebp.pginterface.v2.provider.paypal.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalProperties;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalApiException;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalTransportException;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalPaymentTokenCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalSetupTokenCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalCustomerPaymentTokensResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalPaymentTokenResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalSetupTokenResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code payPalRestClient}를 사용해 페이팔(PayPal) Web SDK v6 무결제 수단 저장
 * ({@code VAULT_WITHOUT_PAYMENT}) 및 정기결제(MIT)를 담당하는 Payment Method Tokens(Vault v3) 6개 엔드포인트
 * (Setup Token 생성·조회, 영구 Payment Token 생성·단건조회·고객별 목록조회·삭제)를 1:1로 호출하는 클라이언트입니다.
 *
 * @see <a href="https://developer.paypal.com/api/payment-tokens/v3/">PayPal Developer - Payment Method Tokens v3 API</a>
 * @see <a href="https://developer.paypal.com/sdk/save-without-purchase/paypal">PayPal Developer - Save PayPal with JavaScript SDK v6</a>
 */
@Component
public class PayPalVaultClient {

    private final RestClient restClient;
    private final PayPalProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;

    /**
     * 페이팔 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아 Vault v3 클라이언트를 초기화합니다.
     *
     * @param restClient {@code payPalRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 페이팔 운영·샌드박스 URL 및 타임아웃 프로퍼티
     * @param objectMapper 응답 및 오류 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public PayPalVaultClient(
            @Qualifier("payPalRestClient") RestClient restClient,
            PayPalProperties properties,
            ObjectMapper objectMapper
    ) {
        this(restClient, properties, objectMapper, null);
    }

    /**
     * 대상 {@code baseUrlOverride}가 바인딩된 불변 클라이언트 뷰를 생성합니다.
     *
     * @param restClient 기반 {@link RestClient}
     * @param properties 페이팔 프로퍼티
     * @param objectMapper JSON 매퍼
     * @param baseUrlOverride 검증된 Base URL 오버라이드({@code null}이면 기본 URL 사용)
     */
    private PayPalVaultClient(
            RestClient restClient,
            PayPalProperties properties,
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
     * @param environment 호출할 대상 엔드포인트 환경
     * @return 대상 환경 URL이 바인딩된 {@link PayPalVaultClient} 뷰
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalVaultClient forEnvironment(EndpointEnvironment environment) {
        return new PayPalVaultClient(restClient, properties, objectMapper, properties.resolveBaseUrl(environment));
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 페이팔 Base URL로 호출하는 불변 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 페이팔 공식 HTTPS 도메인 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link PayPalVaultClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalVaultClient withBaseUrl(String baseUrlOverride) {
        String validated = PayPalClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new PayPalVaultClient(restClient, properties, objectMapper, validated);
    }

    /**
     * Web SDK v6 {@code createPayPalSavePaymentSession} 또는 카드 저장 흐름을 시작할 임시 설정 토큰을 발급받기 위해
     * {@code POST /v3/vault/setup-tokens}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param request 저장 대상 결제수단 및 경험 설정을 담은 요청 DTO
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @return 발급된 Setup Token ID 및 상태를 담은 {@link PayPalSetupTokenResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payment-tokens/v3/#setup-tokens_create">PayPal Developer - Create setup token (Vault v3)</a>
     */
    public PayPalSetupTokenResponse createSetupToken(
            HttpAuth auth, PayPalSetupTokenCreateRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "createSetupToken",
                request, idempotencyKey, PayPalSetupTokenResponse.class, "/v3/vault/setup-tokens");
    }

    /**
     * 발급된 임시 Vault Setup Token의 승인 상태를 확인하기 위해
     * {@code GET /v3/vault/setup-tokens/{id}}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param setupTokenId 조회할 Vault Setup Token ID
     * @return 설정 토큰 상세를 담은 {@link PayPalSetupTokenResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payment-tokens/v3/#setup-tokens_get">PayPal Developer - Retrieve setup token (Vault v3)</a>
     */
    public PayPalSetupTokenResponse getSetupToken(HttpAuth auth, String setupTokenId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(setupTokenId, "setupTokenId");
        return PayPalClientSupport.getJson(
                restClient, objectMapper, auth, baseUrlOverride, "getSetupToken",
                PayPalSetupTokenResponse.class, "/v3/vault/setup-tokens/{id}", safeId);
    }

    /**
     * Web SDK v6에서 구매자 승인이 완료된 {@code vaultSetupToken}을 영구 결제수단 토큰으로 교환하기 위해
     * {@code POST /v3/vault/payment-tokens}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param request 승인된 {@code SETUP_TOKEN} 소스를 담은 요청 DTO
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @return 영구 {@code payment_token} ID와 {@code customer.id}를 담은 {@link PayPalPaymentTokenResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payment-tokens/v3/#payment-tokens_create">PayPal Developer - Create payment token (Vault v3)</a>
     */
    public PayPalPaymentTokenResponse createPaymentToken(
            HttpAuth auth, PayPalPaymentTokenCreateRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "createPaymentToken",
                request, idempotencyKey, PayPalPaymentTokenResponse.class, "/v3/vault/payment-tokens");
    }

    /**
     * 저장된 영구 Vault 결제수단 토큰의 상세 정보를 조회하기 위해
     * {@code GET /v3/vault/payment-tokens/{id}}를 호출합니다(경로 내 토큰 ID는 로그에서 자동 마스킹).
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param paymentTokenId 조회할 영구 Vault 결제 토큰 ID
     * @return 저장된 결제수단 상세를 담은 {@link PayPalPaymentTokenResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payment-tokens/v3/#payment-tokens_get">PayPal Developer - Retrieve payment token (Vault v3)</a>
     */
    public PayPalPaymentTokenResponse getPaymentToken(HttpAuth auth, String paymentTokenId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentTokenId, "paymentTokenId");
        return PayPalClientSupport.getJson(
                restClient, objectMapper, auth, baseUrlOverride, "getPaymentToken",
                PayPalPaymentTokenResponse.class, "/v3/vault/payment-tokens/{id}", safeId);
    }

    /**
     * 특정 페이팔 고객 ID({@code customer_id})에 연결된 모든 Vault 결제수단 토큰 목록을 조회하기 위해
     * {@code GET /v3/vault/payment-tokens?customer_id={customerId}}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param customerId 조회할 페이팔 {@code customer.id}
     * @return 고객의 저장 결제수단 토큰 목록을 담은 {@link PayPalCustomerPaymentTokensResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payment-tokens/v3/#customer_payment-tokens_get">PayPal Developer - List all payment tokens</a>
     */
    public PayPalCustomerPaymentTokensResponse listCustomerPaymentTokens(HttpAuth auth, String customerId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeCustomerId = PathSegmentValidator.requireSafe(customerId, "customerId");
        return PayPalClientSupport.getJson(
                restClient, objectMapper, auth, baseUrlOverride, "listCustomerPaymentTokens",
                PayPalCustomerPaymentTokensResponse.class,
                "/v3/vault/payment-tokens?customer_id={customerId}", safeCustomerId);
    }

    /**
     * 저장된 영구 Vault 결제수단 토큰을 삭제하기 위해
     * {@code DELETE /v3/vault/payment-tokens/{id}}를 호출합니다(경로 내 토큰 ID는 로그에서 자동 마스킹).
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param paymentTokenId 삭제할 영구 Vault 결제 토큰 ID
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payment-tokens/v3/#payment-tokens_delete">PayPal Developer - Delete payment token (Vault v3)</a>
     */
    public void deletePaymentToken(HttpAuth auth, String paymentTokenId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentTokenId, "paymentTokenId");
        PayPalClientSupport.sendVoid(
                restClient, objectMapper, auth, baseUrlOverride, "deletePaymentToken",
                "DELETE", null, null, "/v3/vault/payment-tokens/{id}", safeId);
    }
}
