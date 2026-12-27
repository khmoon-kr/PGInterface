package com.nebp.pginterface.v2.provider.stripe.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeApiException;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeTransportException;
import com.nebp.pginterface.v2.provider.stripe.request.StripeCustomerCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentMethodAttachRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeSetupIntentCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.response.StripeCustomerResponse;
import com.nebp.pginterface.v2.provider.stripe.response.StripePaymentMethodResponse;
import com.nebp.pginterface.v2.provider.stripe.response.StripeSetupIntentResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code stripeRestClient}를 사용해 스트라이프(Stripe) 최신 GA API({@code 2026-12-16.endive})의
 * 비과금 수단 등록(SetupIntents), 빌링 고객(Customers) 및 결제수단(PaymentMethods) 조회·연결·분리
 * 엔드포인트를 1:1로 호출하는 클라이언트입니다.
 *
 * <p>실제 결제 승인·매입·취소·환불은 {@link StripePaymentIntentClient}로 분리되어 있습니다.
 *
 * @see <a href="https://docs.stripe.com/api/setup_intents">Stripe API Reference - SetupIntents</a>
 * @see <a href="https://docs.stripe.com/api/customers">Stripe API Reference - Customers</a>
 * @see <a href="https://docs.stripe.com/api/payment_methods">Stripe API Reference - PaymentMethods</a>
 */
@Component
public class StripePaymentMethodClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 스트라이프 전용 {@link RestClient}와 {@link ObjectMapper}를 주입받아 클라이언트를 초기화합니다.
     *
     * @param restClient {@code stripeRestClient} 한정자로 주입되는 전용 {@link RestClient}
     * @param objectMapper 오류 응답 역직렬화용 {@link ObjectMapper}
     */
    public StripePaymentMethodClient(
            @Qualifier("stripeRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 즉시 결제 없이 향후 오프세션·온세션 결제에 사용할 고객 결제수단을 등록·3DS 인증하기 위해
     * {@code POST /v1/setup_intents}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param request SetupIntent 생성 요청 DTO
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return 생성 또는 확정 시도된 {@link StripeSetupIntentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/setup_intents/create">Stripe API Reference - Create a SetupIntent</a>
     */
    public StripeSetupIntentResponse createSetupIntent(
            HttpAuth auth,
            StripeSetupIntentCreateRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "createSetupIntent",
                StripePaymentMethodFormEncoder.encodeSetupIntentCreate(request),
                idempotencyKey,
                StripeSetupIntentResponse.class,
                "/v1/setup_intents"
        );
    }

    /**
     * 기존 {@code SetupIntent}의 등록 완료 상태 및 연결된 {@code payment_method}를 단건 조회하기 위해
     * {@code GET /v1/setup_intents/{id}}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param setupIntentId 조회할 SetupIntent 식별자({@code seti_...}, 경로 세그먼트 검증 수행)
     * @return 조회된 {@link StripeSetupIntentResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code setupIntentId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/setup_intents/retrieve">Stripe API Reference - Retrieve a SetupIntent</a>
     */
    public StripeSetupIntentResponse getSetupIntent(HttpAuth auth, String setupIntentId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(setupIntentId, "setupIntentId");
        return StripeClientSupport.getJson(
                restClient,
                objectMapper,
                auth,
                "getSetupIntent",
                StripeSetupIntentResponse.class,
                "/v1/setup_intents/{id}",
                safeId
        );
    }

    /**
     * 저장 결제수단 및 정기 과금의 주체가 되는 빌링 고객 객체를 생성하기 위해 {@code POST /v1/customers}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param request 고객 프로필·기본 결제수단·메타데이터를 담은 {@link StripeCustomerCreateRequest}
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return 생성된 {@link StripeCustomerResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/customers/create">Stripe API Reference - Create a customer</a>
     */
    public StripeCustomerResponse createCustomer(
            HttpAuth auth,
            StripeCustomerCreateRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "createCustomer",
                StripePaymentMethodFormEncoder.encodeCustomerCreate(request),
                idempotencyKey,
                StripeCustomerResponse.class,
                "/v1/customers"
        );
    }

    /**
     * 스트라이프 고객 식별자({@code cus_...})로 고객 프로필 및 기본 결제수단 설정을 단건 조회하기 위해
     * {@code GET /v1/customers/{id}}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param customerId 조회할 고객 식별자({@code cus_...}, 경로 세그먼트 검증 수행)
     * @return 조회된 {@link StripeCustomerResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code customerId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/customers/retrieve">Stripe API Reference - Retrieve a customer</a>
     */
    public StripeCustomerResponse getCustomer(HttpAuth auth, String customerId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(customerId, "customerId");
        return StripeClientSupport.getJson(
                restClient,
                objectMapper,
                auth,
                "getCustomer",
                StripeCustomerResponse.class,
                "/v1/customers/{id}",
                safeId
        );
    }

    /**
     * 저장된 {@code PaymentMethod}의 비민감 카드 메타데이터(브랜드·끝 4자리·만료일)와 연결 고객을 조회하기 위해
     * {@code GET /v1/payment_methods/{id}}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param paymentMethodId 조회할 PaymentMethod 식별자({@code pm_...}, 경로 세그먼트 검증 수행)
     * @return 조회된 {@link StripePaymentMethodResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentMethodId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_methods/retrieve">Stripe API Reference - Retrieve a PaymentMethod</a>
     */
    public StripePaymentMethodResponse getPaymentMethod(HttpAuth auth, String paymentMethodId) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentMethodId, "paymentMethodId");
        return StripeClientSupport.getJson(
                restClient,
                objectMapper,
                auth,
                "getPaymentMethod",
                StripePaymentMethodResponse.class,
                "/v1/payment_methods/{id}",
                safeId
        );
    }

    /**
     * 기존 {@code PaymentMethod}를 지정한 고객({@code cus_...})에게 연결하기 위해
     * {@code POST /v1/payment_methods/{id}/attach}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param paymentMethodId 연결할 PaymentMethod 식별자({@code pm_...}, 경로 세그먼트 검증 수행)
     * @param request 연결 대상 고객을 지정한 {@link StripePaymentMethodAttachRequest}
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return 고객이 연결된 {@link StripePaymentMethodResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentMethodId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_methods/attach">Stripe API Reference - Attach a PaymentMethod to a Customer</a>
     */
    public StripePaymentMethodResponse attachPaymentMethod(
            HttpAuth auth,
            String paymentMethodId,
            StripePaymentMethodAttachRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentMethodId, "paymentMethodId");
        Objects.requireNonNull(request, "request must not be null");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "attachPaymentMethod",
                StripePaymentMethodFormEncoder.encodeAttach(request),
                idempotencyKey,
                StripePaymentMethodResponse.class,
                "/v1/payment_methods/{id}/attach",
                safeId
        );
    }

    /**
     * 고객에게 연결된 {@code PaymentMethod}를 영구 분리(비활성화)하기 위해
     * {@code POST /v1/payment_methods/{id}/detach}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증(또는 Connect {@code Stripe-Account} 조합) 정보
     * @param paymentMethodId 분리할 PaymentMethod 식별자({@code pm_...}, 경로 세그먼트 검증 수행)
     * @param idempotencyKey {@code Idempotency-Key} 헤더 값(선택)
     * @return {@code customer = null}로 분리된 {@link StripePaymentMethodResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentMethodId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws StripeApiException 스트라이프가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws StripeTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.stripe.com/api/payment_methods/detach">Stripe API Reference - Detach a PaymentMethod from a Customer</a>
     */
    public StripePaymentMethodResponse detachPaymentMethod(
            HttpAuth auth,
            String paymentMethodId,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safeId = PathSegmentValidator.requireSafe(paymentMethodId, "paymentMethodId");
        return StripeClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                "detachPaymentMethod",
                StripePaymentMethodFormEncoder.emptyForm(),
                idempotencyKey,
                StripePaymentMethodResponse.class,
                "/v1/payment_methods/{id}/detach",
                safeId
        );
    }
}
