package com.nebp.pginterface.v2.provider.stripe.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeApiException;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeTransportException;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCancelRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCaptureRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentConfirmRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeRefundCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.response.StripePaymentIntentResponse;
import com.nebp.pginterface.v2.provider.stripe.response.StripeRefundResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code stripeRestClient}를 사용해 스트라이프(Stripe) 최신 GA API({@code 2026-12-16.endive})의
 * PaymentIntents 생성·확정·수동 매입·취소·단건 조회 및 Refunds 생성·단건 조회 엔드포인트를 1:1로 호출하는 클라이언트입니다.
 *
 * <p>비과금 결제수단 등록(SetupIntents), 고객(Customers) 및 결제수단(PaymentMethods) 관리는
 * {@link StripePaymentMethodClient}로 분리되어 있습니다. 인증은 단일 스토어 {@code BearerAuth.of(secretKey)} 또는
 * Connect 위임 조합({@code BearerAuth.of(secretKey).andThen(HeaderAuth.of("Stripe-Account", accountId))})을 모두 수용합니다.
 *
 * @see <a href="https://docs.stripe.com/api/payment_intents">Stripe API Reference - PaymentIntents</a>
 * @see <a href="https://docs.stripe.com/api/refunds">Stripe API Reference - Refunds</a>
 * @see <a href="https://docs.stripe.com/api/idempotent_requests">Stripe API Reference - Idempotent Requests</a>
 */
@Component
public class StripePaymentIntentClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 스트라이프 전용 {@link RestClient}와 {@link ObjectMapper}를 주입받아 클라이언트를 초기화합니다.
     *
     * @param restClient {@code stripeRestClient} 한정자로 주입되는 전용 {@link RestClient}
     * @param objectMapper 오류 응답 역직렬화용 {@link ObjectMapper}
     */
    public StripePaymentIntentClient(
            @Qualifier("stripeRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 신규 {@code PaymentIntent} 생성(단건 CIT, 카드 저장 {@code setup_future_usage}, 또는 저장 수단 오프세션 MIT 과금)을
     * 위해 {@code POST /v1/payment_intents}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param request PaymentIntent 생성 요청 DTO
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택, 공백·{@code null}이면 미전송)
     * @return 생성 또는 즉시 승인 시도된 {@link StripePaymentIntentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_intents/create">Stripe API Reference - Create a PaymentIntent</a>
     */
    public StripePaymentIntentResponse createPaymentIntent(
            HttpAuth auth,
            StripePaymentIntentCreateRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "createPaymentIntent",
                StripePaymentIntentFormEncoder.encodeCreate(request),
                idempotencyKey,
                StripePaymentIntentResponse.class,
                "/v1/payment_intents"
        );
    }

    /**
     * 미확정 {@code PaymentIntent}를 승인 확정하기 위해 {@code POST /v1/payment_intents/{id}/confirm}을 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param paymentIntentId 확정할 PaymentIntent 식별자({@code pi_...}, 경로 세그먼트 검증 수행)
     * @param request 확정 시 추가할 결제수단·복귀 URL 옵션 DTO
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return 확정 또는 {@code requires_action}(3DS) 상태의 {@link StripePaymentIntentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentIntentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_intents/confirm">Stripe API Reference - Confirm a PaymentIntent</a>
     */
    public StripePaymentIntentResponse confirmPaymentIntent(
            HttpAuth auth,
            String paymentIntentId,
            StripePaymentIntentConfirmRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentIntentId, "paymentIntentId");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "confirmPaymentIntent",
                StripePaymentIntentFormEncoder.encodeConfirm(request),
                idempotencyKey,
                StripePaymentIntentResponse.class,
                "/v1/payment_intents/{id}/confirm",
                safeId
        );
    }

    /**
     * {@code requires_capture} 상태인 수동 매입 {@code PaymentIntent}를 전액 또는 부분 매입하기 위해
     * {@code POST /v1/payment_intents/{id}/capture}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param paymentIntentId 매입할 PaymentIntent 식별자({@code pi_...}, 경로 세그먼트 검증 수행)
     * @param request 전액 또는 부분 매입 요청 DTO({@link StripePaymentIntentCaptureRequest#full()} 등)
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return 매입 처리된 {@link StripePaymentIntentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentIntentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_intents/capture">Stripe API Reference - Capture a PaymentIntent</a>
     */
    public StripePaymentIntentResponse capturePaymentIntent(
            HttpAuth auth,
            String paymentIntentId,
            StripePaymentIntentCaptureRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentIntentId, "paymentIntentId");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "capturePaymentIntent",
                StripePaymentIntentFormEncoder.encodeCapture(request),
                idempotencyKey,
                StripePaymentIntentResponse.class,
                "/v1/payment_intents/{id}/capture",
                safeId
        );
    }

    /**
     * 미완료 또는 미매입({@code requires_capture}) 상태인 {@code PaymentIntent}를 취소하기 위해
     * {@code POST /v1/payment_intents/{id}/cancel}을 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param paymentIntentId 취소할 PaymentIntent 식별자({@code pi_...}, 경로 세그먼트 검증 수행)
     * @param request 취소 사유 DTO({@link StripePaymentIntentCancelRequest#empty()} 등)
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return {@code canceled} 상태의 {@link StripePaymentIntentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentIntentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_intents/cancel">Stripe API Reference - Cancel a PaymentIntent</a>
     */
    public StripePaymentIntentResponse cancelPaymentIntent(
            HttpAuth auth,
            String paymentIntentId,
            StripePaymentIntentCancelRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentIntentId, "paymentIntentId");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "cancelPaymentIntent",
                StripePaymentIntentFormEncoder.encodeCancel(request),
                idempotencyKey,
                StripePaymentIntentResponse.class,
                "/v1/payment_intents/{id}/cancel",
                safeId
        );
    }

    /**
     * 기존 {@code PaymentIntent}의 최신 승인·3DS·매입 상태와 {@code last_payment_error}를 단건 조회하기 위해
     * {@code GET /v1/payment_intents/{id}}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param paymentIntentId 조회할 PaymentIntent 식별자({@code pi_...}, 경로 세그먼트 검증 수행)
     * @return 조회된 {@link StripePaymentIntentResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentIntentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_intents/retrieve">Stripe API Reference - Retrieve a PaymentIntent</a>
     */
    public StripePaymentIntentResponse getPaymentIntent(HttpAuth auth, String paymentIntentId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentIntentId, "paymentIntentId");
        return StripeClientSupport.getJson(
                restClient,
                objectMapper,
                auth,
                "getPaymentIntent",
                StripePaymentIntentResponse.class,
                "/v1/payment_intents/{id}",
                safeId
        );
    }

    /**
     * 매입 완료된 {@code PaymentIntent}(또는 {@code Charge})에 대해 전액·부분 환불을 생성하기 위해
     * {@code POST /v1/refunds}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param request 환불 대상 인텐트·금액·사유를 담은 {@link StripeRefundCreateRequest}
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return 생성된 환불 응답 {@link StripeRefundResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/refunds/create">Stripe API Reference - Create a refund</a>
     */
    public StripeRefundResponse createRefund(
            HttpAuth auth,
            StripeRefundCreateRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "createRefund",
                StripePaymentIntentFormEncoder.encodeRefund(request),
                idempotencyKey,
                StripeRefundResponse.class,
                "/v1/refunds"
        );
    }

    /**
     * 특정 환불 건({@code refundId})의 최신 처리 상태를 단건 조회하기 위해 {@code GET /v1/refunds/{id}}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param refundId 조회할 환불 식별자({@code re_...}, 경로 세그먼트 검증 수행)
     * @return 조회된 환불 상세 {@link StripeRefundResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code refundId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/refunds/retrieve">Stripe API Reference - Retrieve a refund</a>
     */
    public StripeRefundResponse getRefund(HttpAuth auth, String refundId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(refundId, "refundId");
        return StripeClientSupport.getJson(
                restClient,
                objectMapper,
                auth,
                "getRefund",
                StripeRefundResponse.class,
                "/v1/refunds/{id}",
                safeId
        );
    }
}
