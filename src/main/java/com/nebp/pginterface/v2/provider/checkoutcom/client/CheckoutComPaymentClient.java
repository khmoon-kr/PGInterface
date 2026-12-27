package com.nebp.pginterface.v2.provider.checkoutcom.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComProperties;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComApiException;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComTransportException;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComCaptureRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComPaymentRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComRefundRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComVoidRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComActionAcceptedResponse;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComPaymentActionsResponse;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComPaymentResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code checkoutComRestClient}를 사용해 체크아웃닷컴(Checkout.com) Unified Payments
 * 승인·정기결제 요청, 단건 조회, 액션 이력 조회, 수동 매입(Capture), 승인 취소(Void) 및 환불(Refund)
 * REST API를 1:1로 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>Flow / Payment Sessions API는 {@link CheckoutComSessionClient}로 분리되어 있으며,
 * 가맹점마다 고유 서브도메인({@code https://{prefix}.api.checkout.com})을 사용하는 경우
 * {@link #withBaseUrl(String)}로 하부 커넥션 풀을 공유하는 테넌트 전용 뷰를 파생해 호출할 수 있습니다.
 *
 * @see <a href="https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-using-the-payments-api">Checkout.com Docs - Accept a payment using the Payments API</a>
 * @see <a href="https://api-reference.checkout.com/tag/payments">Checkout.com API Reference - Payments</a>
 * @see <a href="https://www.checkout.com/docs/developer-resources/api/idempotency">Checkout.com Docs - Idempotency</a>
 */
@Component
public class CheckoutComPaymentClient {

    private final RestClient restClient;
    private final CheckoutComProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;

    /**
     * 체크아웃닷컴 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아
     * 결제·사후관리 클라이언트를 초기화합니다.
     *
     * @param restClient {@code checkoutComRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 체크아웃닷컴 기본 URL 및 타임아웃 프로퍼티
     * @param objectMapper 오류 응답 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public CheckoutComPaymentClient(
            @Qualifier("checkoutComRestClient") RestClient restClient,
            CheckoutComProperties properties,
            ObjectMapper objectMapper
    ) {
        this(restClient, properties, objectMapper, null);
    }

    /**
     * 검증된 테넌트별 {@code baseUrlOverride}를 바인딩한 불변 클라이언트 뷰를 생성하는 내부 생성자입니다.
     *
     * @param restClient 기반 {@link RestClient}
     * @param properties 체크아웃닷컴 프로퍼티
     * @param objectMapper 오류 파싱용 {@link ObjectMapper}
     * @param baseUrlOverride 검증된 테넌트 Base URL({@code null}이면 기본 URL 사용)
     */
    private CheckoutComPaymentClient(
            RestClient restClient,
            CheckoutComProperties properties,
            ObjectMapper objectMapper,
            String baseUrlOverride
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.baseUrlOverride = baseUrlOverride;
    }

    /**
     * 하부 커넥션 풀과 인터셉터를 그대로 공유하면서 검증된 스토어별 서브도메인 Base URL
     * (예: {@link CheckoutComProperties#liveBaseUrl(String)})로 요청을 전송하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param baseUrlOverride 스토어별 체크아웃닷컴 Base URL(공식 {@code *.api.checkout.com} 또는 설정된 Origin만 허용)
     * @return 지정된 Base URL이 바인딩된 {@link CheckoutComPaymentClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 호스트·스킴·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://www.checkout.com/docs/developer-resources/api/api-endpoints">Checkout.com Docs - API endpoints</a>
     */
    public CheckoutComPaymentClient withBaseUrl(String baseUrlOverride) {
        String validated = CheckoutComClientSupport.validateBaseUrlOverride(baseUrlOverride, properties.baseUrl());
        return new CheckoutComPaymentClient(restClient, properties, objectMapper, validated);
    }

    /**
     * 일회용 토큰, 저장된 Instrument ID(CIT/MIT 정기결제), 네트워크 토큰 또는 카드 정보를 사용해
     * 결제 승인을 요청하기 위해 {@code POST /payments}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param request 결제 승인 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Cko-Idempotency-Key} 헤더 값(선택)
     * @return 승인 또는 비동기 리다이렉트 대기 결과 {@link CheckoutComPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-using-the-payments-api">Checkout.com Docs - Accept a payment using the Payments API</a>
     * @see <a href="https://api-reference.checkout.com/tag/payments">Checkout.com API Reference - Request a payment (POST /payments)</a>
     */
    public CheckoutComPaymentResponse requestPayment(
            BearerAuth auth,
            CheckoutComPaymentRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        Objects.requireNonNull(request, "request must not be null");
        return CheckoutComClientSupport.execute("requestPayment", () -> authenticatedClient.post()
                .uri("/payments")
                .headers(headers -> CheckoutComClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComPaymentResponse.class));
    }

    /**
     * Flow 결제 또는 Unified Payments 거래의 최신 상태와 잔액({@code balances})을 결제 식별자({@code paymentId})로
     * 단건 조회하기 위해 {@code GET /payments/{id}}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param paymentId 조회할 결제 식별자(예: {@code pay_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 조회된 결제 상세 정보 {@link CheckoutComPaymentResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://api-reference.checkout.com/tag/payments">Checkout.com API Reference - Get payment details (GET /payments/{id})</a>
     */
    public CheckoutComPaymentResponse getPayment(BearerAuth auth, String paymentId) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        String safePaymentId = PathSegmentValidator.requireSafe(paymentId, "paymentId");
        return CheckoutComClientSupport.execute("getPayment", () -> authenticatedClient.get()
                .uri("/payments/{id}", safePaymentId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComPaymentResponse.class));
    }

    /**
     * 특정 결제({@code paymentId})의 전체 생애주기 액션 이력(승인·매입·취소·환불)을 조회하기 위해
     * {@code GET /payments/{id}/actions}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param paymentId 조회할 결제 식별자(예: {@code pay_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 액션 이력 불변 목록을 담은 {@link CheckoutComPaymentActionsResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.checkout.com/docs/payments/manage-payments/get-payment-actions">Checkout.com Docs - Get payment actions</a>
     * @see <a href="https://api-reference.checkout.com/tag/payments">Checkout.com API Reference - Get payment actions (GET /payments/{id}/actions)</a>
     */
    public CheckoutComPaymentActionsResponse getPaymentActions(BearerAuth auth, String paymentId) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        String safePaymentId = PathSegmentValidator.requireSafe(paymentId, "paymentId");
        return CheckoutComClientSupport.execute("getPaymentActions", () -> authenticatedClient.get()
                .uri("/payments/{id}/actions", safePaymentId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComPaymentActionsResponse.class));
    }

    /**
     * 수동 매입 대기({@code capture = false}) 상태인 승인 거래를 전액 또는 부분 매입하기 위해
     * {@code POST /payments/{id}/captures}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param paymentId 매입할 결제 식별자(예: {@code pay_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 매입 금액·유형({@code Final}/{@code NonFinal}) 및 참조 번호를 담은 {@link CheckoutComCaptureRequest}
     * @param idempotencyKey 멱등성 보장을 위한 {@code Cko-Idempotency-Key} 헤더 값(선택)
     * @return 비동기 매입 접수 결과 {@link CheckoutComActionAcceptedResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.checkout.com/docs/payments/manage-payments/capture-a-payment">Checkout.com Docs - Capture a payment</a>
     * @see <a href="https://api-reference.checkout.com/tag/payments">Checkout.com API Reference - Capture a payment (POST /payments/{id}/captures)</a>
     */
    public CheckoutComActionAcceptedResponse capturePayment(
            BearerAuth auth,
            String paymentId,
            CheckoutComCaptureRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        String safePaymentId = PathSegmentValidator.requireSafe(paymentId, "paymentId");
        Objects.requireNonNull(request, "request must not be null");
        return CheckoutComClientSupport.execute("capturePayment", () -> authenticatedClient.post()
                .uri("/payments/{id}/captures", safePaymentId)
                .headers(headers -> CheckoutComClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComActionAcceptedResponse.class));
    }

    /**
     * 아직 매입되지 않은 승인 거래의 잔여 승인 금액을 전액 또는 부분 취소(Void)하기 위해
     * {@code POST /payments/{id}/voids}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param paymentId 취소할 결제 식별자(예: {@code pay_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 승인 취소 금액(전액 취소 시 {@code null}) 및 참조 번호를 담은 {@link CheckoutComVoidRequest}
     * @param idempotencyKey 멱등성 보장을 위한 {@code Cko-Idempotency-Key} 헤더 값(선택)
     * @return 비동기 승인 취소 접수 결과 {@link CheckoutComActionAcceptedResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.checkout.com/docs/payments/manage-payments/void-a-payment">Checkout.com Docs - Void a payment</a>
     * @see <a href="https://api-reference.checkout.com/tag/payments">Checkout.com API Reference - Void a payment (POST /payments/{id}/voids)</a>
     */
    public CheckoutComActionAcceptedResponse voidPayment(
            BearerAuth auth,
            String paymentId,
            CheckoutComVoidRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        String safePaymentId = PathSegmentValidator.requireSafe(paymentId, "paymentId");
        Objects.requireNonNull(request, "request must not be null");
        return CheckoutComClientSupport.execute("voidPayment", () -> authenticatedClient.post()
                .uri("/payments/{id}/voids", safePaymentId)
                .headers(headers -> CheckoutComClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComActionAcceptedResponse.class));
    }

    /**
     * 매입 완료된 결제 거래를 전액 또는 부분 환불(Refund)하기 위해
     * {@code POST /payments/{id}/refunds}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param paymentId 환불할 결제 식별자(예: {@code pay_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 환불 금액(전액 환불 시 {@code null}) 및 참조 번호를 담은 {@link CheckoutComRefundRequest}
     * @param idempotencyKey 멱등성 보장을 위한 {@code Cko-Idempotency-Key} 헤더 값(선택)
     * @return 비동기 환불 접수 결과 {@link CheckoutComActionAcceptedResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.checkout.com/docs/payments/manage-payments/refund-a-payment/refund-a-payment-with-a-reference">Checkout.com Docs - Refund a payment with a reference</a>
     * @see <a href="https://api-reference.checkout.com/tag/payments">Checkout.com API Reference - Refund a payment (POST /payments/{id}/refunds)</a>
     */
    public CheckoutComActionAcceptedResponse refundPayment(
            BearerAuth auth,
            String paymentId,
            CheckoutComRefundRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        String safePaymentId = PathSegmentValidator.requireSafe(paymentId, "paymentId");
        Objects.requireNonNull(request, "request must not be null");
        return CheckoutComClientSupport.execute("refundPayment", () -> authenticatedClient.post()
                .uri("/payments/{id}/refunds", safePaymentId)
                .headers(headers -> CheckoutComClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComActionAcceptedResponse.class));
    }
}
