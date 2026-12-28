package com.nebp.pginterface.v2.provider.paypal.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalProperties;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalApiException;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalTransportException;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOAuthTokenRequest;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalOAuthTokenResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code payPalRestClient}를 사용해 페이팔(PayPal) OAuth 2.0 서버 {@code access_token} 및
 * 프론트엔드 PayPal JavaScript Web SDK v6 초기화용 브라우저 안전 {@code client_token} 발급
 * ({@code POST /v1/oauth2/token}) API를 1:1로 호출하는 클라이언트입니다.
 *
 * <p>운영({@code https://api-m.paypal.com})과 샌드박스({@code https://api-m.sandbox.paypal.com}) 환경을
 * {@link #forEnvironment(EndpointEnvironment)} 및 {@link #withBaseUrl(String)}로 하부 커넥션 풀을 공유하며
 * 요청 단위로 전환할 수 있습니다.
 *
 * @see <a href="https://developer.paypal.com/sdk/js/set-up">PayPal Developer - Set up JavaScript SDK v6</a>
 * @see <a href="https://developer.paypal.com/api/rest/authentication/">PayPal Developer - REST API Authentication</a>
 */
@Component
public class PayPalAuthClient {

    private final RestClient restClient;
    private final PayPalProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;

    /**
     * 페이팔 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아 인증 클라이언트를 초기화합니다.
     *
     * @param restClient {@code payPalRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 페이팔 운영·샌드박스 URL 및 타임아웃 프로퍼티
     * @param objectMapper 응답 및 오류 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public PayPalAuthClient(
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
    private PayPalAuthClient(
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
     * @return 대상 환경 URL이 바인딩된 {@link PayPalAuthClient} 뷰
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalAuthClient forEnvironment(EndpointEnvironment environment) {
        return new PayPalAuthClient(restClient, properties, objectMapper, properties.resolveBaseUrl(environment));
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 페이팔 Base URL로 호출하는 불변 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 페이팔 공식 HTTPS 도메인 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link PayPalAuthClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://developer.paypal.com/api/rest/requests/">PayPal Developer - REST API Requests</a>
     */
    public PayPalAuthClient withBaseUrl(String baseUrlOverride) {
        String validated = PayPalClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new PayPalAuthClient(restClient, properties, objectMapper, validated);
    }

    /**
     * 스토어별 {@code clientId:clientSecret} {@link BasicAuth}로 {@code POST /v1/oauth2/token}을 호출하여
     * 서버 API용 {@code access_token} 또는 프론트엔드 Web SDK v6 초기화용 브라우저 안전 {@code client_token}을 발급받습니다.
     *
     * @param auth {@code PayPalAuth.clientCredentials(clientId, clientSecret)}로 생성한 {@link BasicAuth}
     * @param request 서버 토큰({@link PayPalOAuthTokenRequest#serverAccessToken()}) 또는 Web SDK v6 클라이언트 토큰 요청 DTO
     * @return 발급된 토큰 및 만료 시간({@code expires_in})을 담은 {@link PayPalOAuthTokenResponse}
     * @throws PayPalApiException 인증 실패({@code invalid_client}) 등 HTTP 오류 응답을 수신한 경우
     * @throws PayPalTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://developer.paypal.com/sdk/js/set-up">PayPal Developer - Set up JavaScript SDK v6 (Client Token)</a>
     * @see <a href="https://developer.paypal.com/api/rest/authentication/">PayPal Developer - Generate OAuth 2.0 Access Token</a>
     */
    public PayPalOAuthTokenResponse issueToken(BasicAuth auth, PayPalOAuthTokenRequest request) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return PayPalClientSupport.postForm(
                restClient,
                objectMapper,
                auth,
                baseUrlOverride,
                "issueToken",
                encodeOAuthForm(request),
                PayPalOAuthTokenResponse.class,
                "/v1/oauth2/token"
        );
    }

    /**
     * {@link PayPalOAuthTokenRequest}를 페이팔 {@code /v1/oauth2/token} 규격의
     * {@code application/x-www-form-urlencoded} 문자열로 인코딩합니다.
     *
     * @param request OAuth2 토큰 요청 DTO
     * @return URL 인코딩된 Form 본문 문자열
     */
    private static String encodeOAuthForm(PayPalOAuthTokenRequest request) {
        StringBuilder sb = new StringBuilder();
        appendFormField(sb, "grant_type", request.grantType());
        appendFormField(sb, "response_type", request.responseType());
        appendFormField(sb, "intent", request.intent());
        if (request.domains() != null && !request.domains().isEmpty()) {
            appendFormField(sb, "domains[]", String.join(",", request.domains()));
        }
        appendFormField(sb, "target_customer_id", request.targetCustomerId());
        if (request.ignoreCache() != null) {
            appendFormField(sb, "ignoreCache", String.valueOf(request.ignoreCache()));
        }
        return sb.toString();
    }

    /**
     * Form-UrlEncoded 필드를 UTF-8로 퍼센트 인코딩하여 버퍼에 추가합니다.
     *
     * @param sb 누적할 버퍼
     * @param name 파라미터 이름
     * @param value 파라미터 값(비어 있으면 생략)
     */
    private static void appendFormField(StringBuilder sb, String name, String value) {
        if (!StringUtils.hasText(value)) {
            return;
        }
        if (!sb.isEmpty()) {
            sb.append('&');
        }
        sb.append(URLEncoder.encode(name, StandardCharsets.UTF_8))
                .append('=')
                .append(URLEncoder.encode(value.trim(), StandardCharsets.UTF_8));
    }
}

