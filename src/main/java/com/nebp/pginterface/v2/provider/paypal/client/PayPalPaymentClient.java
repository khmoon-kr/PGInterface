package com.nebp.pginterface.v2.provider.paypal.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalProperties;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalApiException;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalTransportException;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalAuthorizationCaptureRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalReauthorizeRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalRefundRequest;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalAuthorizationResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalCaptureResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalRefundResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code payPalRestClient}를 사용해 페이팔(PayPal) Payments v2 사후 결제 관리 API
 * (선승인 조회·매입·재승인·승인취소[Void], 매입 조회·환불, 환불 조회) 7개 엔드포인트를 1:1로 호출하는 클라이언트입니다.
 *
 * @see <a href="https://developer.paypal.com/api/payments/v2/">PayPal Developer - Payments v2 API Reference</a>
 */
@Component
public class PayPalPaymentClient {

    private final RestClient restClient;
    private final PayPalProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;

    /**
     * 페이팔 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아 Payments v2 클라이언트를 초기화합니다.
     *
     * @param restClient {@code payPalRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 페이팔 운영·샌드박스 URL 및 타임아웃 프로퍼티
     * @param objectMapper 응답 및 오류 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public PayPalPaymentClient(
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
    private PayPalPaymentClient(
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
     * @return 대상 환경 URL이 바인딩된 {@link PayPalPaymentClient} 뷰
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalPaymentClient forEnvironment(EndpointEnvironment environment) {
        return new PayPalPaymentClient(restClient, properties, objectMapper, properties.resolveBaseUrl(environment));
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 페이팔 Base URL로 호출하는 불변 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 페이팔 공식 HTTPS 도메인 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link PayPalPaymentClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalPaymentClient withBaseUrl(String baseUrlOverride) {
        String validated = PayPalClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new PayPalPaymentClient(restClient, properties, objectMapper, validated);
    }

    /**
     * 선승인(Authorization) 건의 상세 상태를 조회하기 위해
     * {@code GET /v2/payments/authorizations/{authorization_id}}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param authorizationId 조회할 페이팔 승인 ID
     * @return 승인 상세를 담은 {@link PayPalAuthorizationResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payments/v2/#authorizations_get">PayPal Developer - Show details for authorized payment</a>
     */
    public PayPalAuthorizationResponse getAuthorization(HttpAuth auth, String authorizationId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(authorizationId, "authorizationId");
        return PayPalClientSupport.getJson(
                restClient, objectMapper, auth, baseUrlOverride, "getAuthorization",
                PayPalAuthorizationResponse.class, "/v2/payments/authorizations/{id}", safeId);
    }

    /**
     * 선승인된 결제를 전액 또는 부분 매입 확정하기 위해
     * {@code POST /v2/payments/authorizations/{authorization_id}/capture}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param authorizationId 매입할 페이팔 승인 ID
     * @param request 매입 금액·송장번호·최종매입 여부 요청 DTO({@code null}이면 빈 JSON {@code {}} 전송)
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @return 생성된 매입 결과를 담은 {@link PayPalCaptureResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payments/v2/#authorizations_capture">PayPal Developer - Capture authorized payment</a>
     */
    public PayPalCaptureResponse captureAuthorization(
            HttpAuth auth, String authorizationId, PayPalAuthorizationCaptureRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(authorizationId, "authorizationId");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "captureAuthorization",
                request, idempotencyKey, PayPalCaptureResponse.class,
                "/v2/payments/authorizations/{id}/capture", safeId);
    }

    /**
     * 3일 명예 기간(Honor Period)이 경과한 페이팔 계정 선승인 건을 재승인하기 위해
     * {@code POST /v2/payments/authorizations/{authorization_id}/reauthorize}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param authorizationId 재승인할 페이팔 승인 ID
     * @param request 재승인 금액 요청 DTO({@code null}이면 기존 승인 금액 유지)
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @return 재승인 결과를 담은 {@link PayPalAuthorizationResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payments/v2/#authorizations_reauthorize">PayPal Developer - Reauthorize authorized payment</a>
     */
    public PayPalAuthorizationResponse reauthorizeAuthorization(
            HttpAuth auth, String authorizationId, PayPalReauthorizeRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(authorizationId, "authorizationId");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "reauthorizeAuthorization",
                request, idempotencyKey, PayPalAuthorizationResponse.class,
                "/v2/payments/authorizations/{id}/reauthorize", safeId);
    }

    /**
     * 아직 매입되지 않은 선승인 건을 승인 취소(Void)하기 위해
     * {@code POST /v2/payments/authorizations/{authorization_id}/void}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param authorizationId 승인 취소할 페이팔 승인 ID
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payments/v2/#authorizations_void">PayPal Developer - Void authorized payment</a>
     */
    public void voidAuthorization(HttpAuth auth, String authorizationId, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(authorizationId, "authorizationId");
        PayPalClientSupport.sendVoid(
                restClient, objectMapper, auth, baseUrlOverride, "voidAuthorization",
                "POST", null, idempotencyKey, "/v2/payments/authorizations/{id}/void", safeId);
    }

    /**
     * 매입 완료 건의 상태와 정산 수수료 분해를 조회하기 위해
     * {@code GET /v2/payments/captures/{capture_id}}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param captureId 조회할 페이팔 매입 ID
     * @return 매입 상세를 담은 {@link PayPalCaptureResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payments/v2/#captures_get">PayPal Developer - Show captured payment details</a>
     */
    public PayPalCaptureResponse getCapture(HttpAuth auth, String captureId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(captureId, "captureId");
        return PayPalClientSupport.getJson(
                restClient, objectMapper, auth, baseUrlOverride, "getCapture",
                PayPalCaptureResponse.class, "/v2/payments/captures/{id}", safeId);
    }

    /**
     * 매입 완료 건을 전액 또는 부분 환불하기 위해
     * {@code POST /v2/payments/captures/{capture_id}/refund}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param captureId 환불할 페이팔 매입 ID
     * @param request 환불 금액·사유 요청 DTO({@code null} 또는 {@code amount == null}이면 전액 환불)
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @return 환불 결과 및 수수료 반환 내역을 담은 {@link PayPalRefundResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payments/v2/#captures_refund">PayPal Developer - Refund captured payment</a>
     */
    public PayPalRefundResponse refundCapture(
            HttpAuth auth, String captureId, PayPalRefundRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(captureId, "captureId");
        return PayPalClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "refundCapture",
                request, idempotencyKey, PayPalRefundResponse.class,
                "/v2/payments/captures/{id}/refund", safeId);
    }

    /**
     * 특정 환불 건의 처리 상태와 금액 분해를 조회하기 위해
     * {@code GET /v2/payments/refunds/{refund_id}}를 호출합니다.
     *
     * @param auth 서버 {@code access_token} 기반 {@link HttpAuth}
     * @param refundId 조회할 페이팔 환불 ID
     * @return 환불 상세를 담은 {@link PayPalRefundResponse}
     * @throws PayPalApiException HTTP {@code 4xx}/{@code 5xx} 오류가 발생한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/api/payments/v2/#refunds_get">PayPal Developer - Show refund details</a>
     */
    public PayPalRefundResponse getRefund(HttpAuth auth, String refundId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(refundId, "refundId");
        return PayPalClientSupport.getJson(
                restClient, objectMapper, auth, baseUrlOverride, "getRefund",
                PayPalRefundResponse.class, "/v2/payments/refunds/{id}", safeId);
    }
}
