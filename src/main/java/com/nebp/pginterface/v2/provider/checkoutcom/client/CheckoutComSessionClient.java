package com.nebp.pginterface.v2.provider.checkoutcom.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComProperties;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComApiException;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComTransportException;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionCompleteRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionCreateRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionSubmitRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComSessionResponse;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComSessionSubmitResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code checkoutComRestClient}를 사용해 체크아웃닷컴(Checkout.com) Flow / Payment Sessions
 * API(세션 생성, 기존 세션 제출, 사전 세션 없는 즉시 결제 완료)를 1:1로 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>운영({@code https://api.checkout.com})과 샌드박스({@code https://api.sandbox.checkout.com}) 및
 * 스토어별 고유 서브도메인({@code https://{prefix}.api.checkout.com})을
 * {@link #forEnvironment(EndpointEnvironment)}, {@link #forSubdomain(String, EndpointEnvironment)},
 * {@link #withBaseUrl(String)}로 하부 커넥션 풀을 공유하며 동적 전환할 수 있습니다.
 *
 * @see <a href="https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-on-your-website/get-started-with-flow">Checkout.com Docs - Get started with Flow</a>
 * @see <a href="https://api-reference.checkout.com/tag/flow">Checkout.com API Reference - Flow (Payment Sessions)</a>
 */
@Component
public class CheckoutComSessionClient {

    private final RestClient restClient;
    private final CheckoutComProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;

    /**
     * 체크아웃닷컴 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아
     * Flow 세션 클라이언트를 초기화합니다.
     *
     * @param restClient {@code checkoutComRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 체크아웃닷컴 운영·샌드박스 URL 및 타임아웃 프로퍼티
     * @param objectMapper 오류 응답 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public CheckoutComSessionClient(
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
    private CheckoutComSessionClient(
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
     * 하부 커넥션 풀과 인터셉터를 공유하면서 지정한 {@link EndpointEnvironment}(운영 {@code LIVE} 또는
     * 샌드박스 {@code SANDBOX}) 기본 엔드포인트로 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param environment 호출할 대상 엔드포인트 환경({@link EndpointEnvironment#LIVE} 또는 {@link EndpointEnvironment#SANDBOX})
     * @return 대상 환경 URL이 바인딩된 {@link CheckoutComSessionClient} 뷰
     * @see <a href="https://www.checkout.com/docs/developer-resources/api/api-endpoints">Checkout.com Docs - API endpoints</a>
     */
    public CheckoutComSessionClient forEnvironment(EndpointEnvironment environment) {
        return new CheckoutComSessionClient(
                restClient,
                properties,
                objectMapper,
                properties.resolveBaseUrl(environment)
        );
    }

    /**
     * 하부 커넥션 풀과 인터셉터를 공유하면서 가맹점 고유 서브도메인 접두사와 {@link EndpointEnvironment}에 대응하는
     * URL({@code https://{prefix}.api.checkout.com} 또는 {@code https://{prefix}.api.sandbox.checkout.com})로
     * 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param subdomainPrefix 가맹점 고유 서브도메인 접두사
     * @param environment 호출할 대상 엔드포인트 환경
     * @return 테넌트 서브도메인 및 환경이 바인딩된 {@link CheckoutComSessionClient} 뷰
     * @see <a href="https://www.checkout.com/docs/developer-resources/api/api-endpoints">Checkout.com Docs - API endpoints</a>
     */
    public CheckoutComSessionClient forSubdomain(String subdomainPrefix, EndpointEnvironment environment) {
        return withBaseUrl(CheckoutComProperties.resolveSubdomainBaseUrl(subdomainPrefix, environment));
    }

    /**
     * 하부 커넥션 풀과 인터셉터를 그대로 공유하면서 검증된 스토어별 서브도메인 Base URL로 요청을 전송하는
     * 불변 클라이언트 뷰를 반환합니다.
     *
     * @param baseUrlOverride 스토어별 체크아웃닷컴 Base URL(공식 도메인 또는 설정된 Origin만 허용)
     * @return 지정된 Base URL이 바인딩된 {@link CheckoutComSessionClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 호스트·스킴·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://www.checkout.com/docs/developer-resources/api/api-endpoints">Checkout.com Docs - API endpoints</a>
     */
    public CheckoutComSessionClient withBaseUrl(String baseUrlOverride) {
        String validated = CheckoutComClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new CheckoutComSessionClient(restClient, properties, objectMapper, validated);
    }

    /**
     * 프론트엔드 Flow 컴포넌트를 마운트하기 위한 새 결제 세션을 생성하기 위해 {@code POST /payment-sessions}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param request 결제 세션 생성 요청 DTO
     * @param idempotencyKey {@code Cko-Idempotency-Key} 헤더 값(선택)
     * @return 생성된 세션 식별자·시크릿·토큰을 담은 {@link CheckoutComSessionResponse}
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://api-reference.checkout.com/tag/flow/POST/payment-sessions">Checkout.com API Reference - Request a Payment Session</a>
     */
    public CheckoutComSessionResponse createSession(
            BearerAuth auth,
            CheckoutComSessionCreateRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        Objects.requireNonNull(request, "request must not be null");
        return CheckoutComClientSupport.execute("createSession", () -> authenticatedClient.post()
                .uri("/payment-sessions")
                .headers(headers -> CheckoutComClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComSessionResponse.class));
    }

    /**
     * 기존 결제 세션({@code sessionId})에 대해 수집한 {@code session_data}를 제출하기 위해
     * {@code POST /payment-sessions/{id}/submit}을 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param sessionId 제출할 결제 세션 식별자({@code ps_...})
     * @param request 세션 제출 요청 DTO
     * @param idempotencyKey {@code Cko-Idempotency-Key} 헤더 값(선택)
     * @return 결제 상태 및 후속 액션 정보를 담은 {@link CheckoutComSessionSubmitResponse}
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://api-reference.checkout.com/tag/flow">Checkout.com API Reference - Submit a Payment Session</a>
     */
    public CheckoutComSessionSubmitResponse submitSession(
            BearerAuth auth,
            String sessionId,
            CheckoutComSessionSubmitRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        String safeSessionId = PathSegmentValidator.requireSafe(sessionId, "sessionId");
        Objects.requireNonNull(request, "request must not be null");
        return CheckoutComClientSupport.execute("submitSession", () -> authenticatedClient.post()
                .uri("/payment-sessions/{id}/submit", safeSessionId)
                .headers(headers -> CheckoutComClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComSessionSubmitResponse.class));
    }

    /**
     * 초기 세션 생성 없이 수집한 {@code session_data}로 즉시 결제를 완료하기 위해
     * {@code POST /payment-sessions/complete}를 호출합니다.
     *
     * @param auth 스토어별 체크아웃닷컴 Bearer 인증 정보
     * @param request 세션 생성·결제 통합 완료 요청 DTO
     * @param idempotencyKey {@code Cko-Idempotency-Key} 헤더 값(선택)
     * @return 결제 식별자·상태를 담은 {@link CheckoutComSessionSubmitResponse}
     * @throws CheckoutComApiException 체크아웃닷컴이 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws CheckoutComTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://api-reference.checkout.com/tag/flow/POST/payment-sessions/complete">Checkout.com API Reference - Complete Payment Session</a>
     */
    public CheckoutComSessionSubmitResponse completeSession(
            BearerAuth auth,
            CheckoutComSessionCompleteRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = CheckoutComClientSupport.prepareClient(restClient, auth, baseUrlOverride);
        Objects.requireNonNull(request, "request must not be null");
        return CheckoutComClientSupport.execute("completeSession", () -> authenticatedClient.post()
                .uri("/payment-sessions/complete")
                .headers(headers -> CheckoutComClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, CheckoutComClientSupport.errorHandler(objectMapper))
                .body(CheckoutComSessionSubmitResponse.class));
    }
}
