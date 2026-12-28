package com.nebp.pginterface.v2.provider.paypal.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalProperties;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalApiException;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalTransportException;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderActionRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderUpdateRequest;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalOrderResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code payPalRestClient}를 사용해 페이팔(PayPal) Web SDK v6 체크아웃·Card Fields·Vault 정기결제의
 * 핵심 백엔드 API인 Orders v2 주문 생성, 주문 단건 조회, 주문 부분 수정(JSON Patch), 주문 승인(Authorize) 및
 * 주문 매입(Capture) 엔드포인트를 1:1로 호출하는 클라이언트입니다.
 *
 * @see <a href="https://developer.paypal.com/api/orders/v2/">PayPal Developer - Orders v2 API Reference</a>
 * @see <a href="https://developer.paypal.com/sdk/js/set-up">PayPal Developer - Set up JavaScript SDK v6</a>
 */
@Component
public class PayPalOrderClient {

    private final RestClient restClient;
    private final PayPalProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;

    /**
     * 페이팔 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아 Orders v2 클라이언트를 초기화합니다.
     *
     * @param restClient {@code payPalRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 페이팔 운영·샌드박스 URL 및 타임아웃 프로퍼티
     * @param objectMapper 응답 및 오류 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public PayPalOrderClient(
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
    private PayPalOrderClient(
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
     * @return 대상 환경 URL이 바인딩된 {@link PayPalOrderClient} 뷰
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalOrderClient forEnvironment(EndpointEnvironment environment) {
        return new PayPalOrderClient(restClient, properties, objectMapper, properties.resolveBaseUrl(environment));
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 페이팔 Base URL로 호출하는 불변 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 페이팔 공식 HTTPS 도메인 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link PayPalOrderClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalOrderClient withBaseUrl(String baseUrlOverride) {
        String validated = PayPalClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new PayPalOrderClient(restClient, properties, objectMapper, validated);
    }

    /**
     * Web SDK v6 체크아웃·Card Fields 주문 생성 또는 저장된 {@code vault_id} 기반 정기과금을 위해
     * {@code POST /v2/checkout/orders}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}({@code PayPalAuth.bearer(...)})
     * @param request 주문 생성 요청 DTO
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택, {@code vault_id} 사용 시 필수)
     * @return 생성된 주문 ID·상태·링크를 담은 {@link PayPalOrderResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/orders/v2/#orders_create">PayPal Developer - Create order (Orders v2)</a>
     */
    public PayPalOrderResponse createOrder(
            HttpAuth auth, PayPalOrderCreateRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "createOrder",
                request, idempotencyKey, PayPalOrderResponse.class, "/v2/checkout/orders");
    }

    /**
     * 주문의 현재 상태와 승인·매입 결과를 확인하기 위해 {@code GET /v2/checkout/orders/{id}}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param orderId 조회할 페이팔 주문 ID
     * @return 주문 상세를 담은 {@link PayPalOrderResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/orders/v2/#orders_get">PayPal Developer - Show order details (Orders v2)</a>
     */
    public PayPalOrderResponse getOrder(HttpAuth auth, String orderId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeOrderId = PathSegmentValidator.requireSafe(orderId, "orderId");
        return PayPalClientSupport.getJson(
                restClient, objectMapper, auth, baseUrlOverride, "getOrder",
                PayPalOrderResponse.class, "/v2/checkout/orders/{id}", safeOrderId);
    }

    /**
     * {@code CREATED} 또는 {@code APPROVED} 상태의 주문 금액·배송지·송장번호 등을 갱신하기 위해
     * {@code PATCH /v2/checkout/orders/{id}}를 RFC 6902 JSON Patch 배열로 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param orderId 수정할 페이팔 주문 ID
     * @param request 적용할 JSON Patch 연산 목록을 담은 요청 DTO
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/orders/v2/#orders_patch">PayPal Developer - Update order (Orders v2)</a>
     */
    public void updateOrder(HttpAuth auth, String orderId, PayPalOrderUpdateRequest request) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeOrderId = PathSegmentValidator.requireSafe(orderId, "orderId");
        Objects.requireNonNull(request, "request must not be null");
        PayPalClientSupport.sendVoid(
                restClient, objectMapper, auth, baseUrlOverride, "updateOrder",
                "PATCH", request.operations(), null, "/v2/checkout/orders/{id}", safeOrderId);
    }

    /**
     * 구매자 승인이 완료된 {@code AUTHORIZE} 의도 주문을 승인 확정하기 위해
     * {@code POST /v2/checkout/orders/{id}/authorize}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param orderId 승인할 페이팔 주문 ID
     * @param request 선택적 결제수단 요청 DTO({@code null} 허용 시 빈 JSON {@code {}} 전송)
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @return 승인된 {@code authorizations[]}가 포함된 {@link PayPalOrderResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/orders/v2/#orders_authorize">PayPal Developer - Authorize payment for order</a>
     */
    public PayPalOrderResponse authorizeOrder(
            HttpAuth auth, String orderId, PayPalOrderActionRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeOrderId = PathSegmentValidator.requireSafe(orderId, "orderId");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "authorizeOrder",
                request, idempotencyKey, PayPalOrderResponse.class,
                "/v2/checkout/orders/{id}/authorize", safeOrderId);
    }

    /**
     * Web SDK v6 {@code onApprove(data)} 또는 Card Fields {@code submit()} 완료 후 주문을 최종 매입 확정하기 위해
     * {@code POST /v2/checkout/orders/{id}/capture}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param orderId 매입할 페이팔 주문 ID
     * @param request 선택적 결제수단 요청 DTO({@code null} 허용 시 빈 JSON {@code {}} 전송)
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @return 매입된 {@code captures[]} 및 수수료 분해가 포함된 {@link PayPalOrderResponse}
     * @throws PayPalApiException {@code INSTRUMENT_DECLINED} 등 HTTP {@code 4xx}/{@code 5xx} 오류 발생 시
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/orders/v2/#orders_capture">PayPal Developer - Capture payment for order</a>
     */
    public PayPalOrderResponse captureOrder(
            HttpAuth auth, String orderId, PayPalOrderActionRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeOrderId = PathSegmentValidator.requireSafe(orderId, "orderId");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "captureOrder",
                request, idempotencyKey, PayPalOrderResponse.class,
                "/v2/checkout/orders/{id}/capture", safeOrderId);
    }
}
