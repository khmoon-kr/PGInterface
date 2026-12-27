package com.nebp.pginterface.v2.core.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 코어 HTTP 인프라({@link RestClientFactory}, {@link RestClientOptions}, {@link RestClientSupport},
 * {@link BasicAuth}, {@link BearerAuth}, {@link HeaderAuth}, {@link SensitiveDataMasker},
 * {@link PathSegmentValidator})의 생성·검증·동적 인증·Base URL 오버라이드 및
 * 정책 기반 마스킹 동작을 검증하는 단위 테스트입니다.
 */
@ExtendWith(OutputCaptureExtension.class)
class RestClientFactoryTest {

    /**
     * {@link BasicAuth}의 입력값 검증, {@code null} 비밀번호 정규화 및 {@code toString()} 마스킹을 검증합니다.
     */
    @Test
    void basicAuthValidatesInputsNormalizesPasswordAndMasksToString() {
        BasicAuth keyOnly = BasicAuth.of("sk_live_abc");
        assertThat(keyOnly.username()).isEqualTo("sk_live_abc");
        assertThat(keyOnly.password()).isEmpty();
        assertThat(keyOnly.toString())
                .doesNotContain("sk_live_abc")
                .isEqualTo("BasicAuth[username=[MASKED], password=[MASKED]]");

        BasicAuth pair = BasicAuth.of("merchant_user", null);
        assertThat(pair.username()).isEqualTo("merchant_user");
        assertThat(pair.password()).isEmpty();
        assertThat(pair.toString())
                .doesNotContain("merchant_user")
                .isEqualTo("BasicAuth[username=[MASKED], password=[MASKED]]");

        BasicAuth full = BasicAuth.of("user_1", "pass_secret_1");
        assertThat(full.toString())
                .doesNotContain("user_1")
                .doesNotContain("pass_secret_1")
                .isEqualTo("BasicAuth[username=[MASKED], password=[MASKED]]");

        assertThatThrownBy(() -> BasicAuth.of(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BasicAuth.of("   ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BasicAuth.of("user:colon")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BasicAuth.of("user space")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BasicAuth.of("user\nline")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BasicAuth.of("user_ok", "bad\rpass")).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * {@link BearerAuth}의 토큰 공백·제어문자 검증과 {@code toString()} 마스킹을 검증합니다.
     */
    @Test
    void bearerAuthValidatesTokenAndMasksToString() {
        BearerAuth auth = BearerAuth.of("eyJhbGciOiJIUzI1NiJ9.secret");
        assertThat(auth.token()).isEqualTo("eyJhbGciOiJIUzI1NiJ9.secret");
        assertThat(auth.toString())
                .doesNotContain("eyJhbGciOiJIUzI1NiJ9.secret")
                .isEqualTo("BearerAuth[token=[MASKED]]");

        assertThatThrownBy(() -> BearerAuth.of(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BearerAuth.of("  ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BearerAuth.of("tok with space")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BearerAuth.of("tok\ncrlf")).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * {@link HeaderAuth}의 임의 헤더·커스텀 스킴 생성, {@link HttpAuth#andThen(HttpAuth)} 다중 헤더 조합,
     * {@code toString()} 마스킹 및 공백·콜론·제어문자 차단을 검증합니다.
     */
    @Test
    void headerAuthSupportsCustomSchemesCompositionAndMasksToString() {
        HeaderAuth apiKeyAuth = HeaderAuth.of("X-Api-Key", "pg_secret_key_123");
        assertThat(apiKeyAuth.toString())
                .isEqualTo("HeaderAuth[headerName=X-Api-Key, headerValue=[MASKED]]")
                .doesNotContain("pg_secret_key_123");

        HeaderAuth schemeAuth = HeaderAuth.ofAuthorizationScheme("PortOne", "po_token_456");
        assertThat(schemeAuth.toString())
                .isEqualTo("HeaderAuth[headerName=Authorization, headerValue=[MASKED]]")
                .doesNotContain("po_token_456");

        HttpHeaders headers = new HttpHeaders();
        apiKeyAuth.andThen(schemeAuth).apply(headers);
        assertThat(headers.getFirst("X-Api-Key")).isEqualTo("pg_secret_key_123");
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("PortOne po_token_456");

        assertThatThrownBy(() -> HeaderAuth.of("X:Bad", "val")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HeaderAuth.of("X Bad", "val")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HeaderAuth.of("X-Ok", "bad\r\nvalue")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HeaderAuth.ofAuthorizationScheme("Bad:Scheme", "tok"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> HeaderAuth.ofAuthorizationScheme("Ok", "bad token"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> apiKeyAuth.andThen(null)).isInstanceOf(NullPointerException.class);
    }

    /**
     * {@link RestClientOptions}가 빈 클라이언트명, 잘못된 URL 스킴·호스트 누락 및 0 이하 타임아웃을
     * 거부하는지 검증합니다.
     */
    @Test
    void restClientOptionsValidatesClientNameBaseUrlHostAndPositiveTimeouts() {
        RestClientOptions valid = RestClientOptions.of(
                "SamplePG",
                "https://api.example.com",
                Duration.ofSeconds(3),
                Duration.ofSeconds(10)
        );
        assertThat(valid.clientName()).isEqualTo("SamplePG");
        assertThat(valid.masker()).isNotNull();

        assertThatThrownBy(() -> RestClientOptions.of(
                " ",
                "https://api.example.com",
                Duration.ofSeconds(3),
                Duration.ofSeconds(10)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RestClientOptions.of(
                "SamplePG",
                "ftp://api.example.com",
                Duration.ofSeconds(3),
                Duration.ofSeconds(10)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RestClientOptions.of(
                "SamplePG",
                "https:///invalid",
                Duration.ofSeconds(3),
                Duration.ofSeconds(10)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RestClientOptions.of(
                "SamplePG",
                "https://api.example.com",
                Duration.ZERO,
                Duration.ofSeconds(10)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RestClientOptions.of(
                "SamplePG",
                "https://api.example.com",
                Duration.ofSeconds(3),
                Duration.ofSeconds(-1)
        )).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * {@link RestClientFactory}로 생성한 기반 {@link RestClient}에서
     * {@code withBasicAuth}와 {@code withBearerAuth}로 파생한 클라이언트가 각각 올바른 인증 헤더를
     * 전송하고, 로깅 인터셉터에서는 스킴만 남긴 채 평문 자격 증명을 마스킹하는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void withBasicAuthAndWithBearerAuthReuseBaseClientAndMaskAuthorizationHeaders(CapturedOutput output) {
        AtomicReference<MockRestServiceServer> serverRef = new AtomicReference<>();
        RestClientCustomizer mockCustomizer = builder -> serverRef.set(MockRestServiceServer.bindTo(builder).build());

        RestClientOptions options = RestClientOptions.of(
                "GenericRest",
                "https://api.example.com",
                Duration.ofSeconds(5),
                Duration.ofSeconds(15)
        );
        RestClient baseClient = RestClientFactory.createJsonClient(options, List.of(mockCustomizer));
        MockRestServiceServer server = serverRef.get();

        String basicSecret = "secret_key_basic_123";
        String expectedBasicHeader = "Basic " + Base64.getEncoder()
                .encodeToString((basicSecret + ":").getBytes(StandardCharsets.UTF_8));

        server.expect(requestTo("https://api.example.com/v1/basic-check"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader))
                .andRespond(withSuccess("{\"accessToken\":\"secret_token_in_body\"}", MediaType.APPLICATION_JSON));

        String basicResp = RestClientFactory.withBasicAuth(baseClient, BasicAuth.of(basicSecret))
                .post()
                .uri("/v1/basic-check")
                .body("{\"ok\":true}")
                .retrieve()
                .body(String.class);
        server.verify();
        assertThat(basicResp).contains("secret_token_in_body");

        server.reset();

        String bearerToken = "bearer_live_token_987";
        server.expect(requestTo("https://api.example.com/v1/bearer-check"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken))
                .andRespond(withSuccess("{\"status\":\"OK\"}", MediaType.APPLICATION_JSON));

        String bearerResp = RestClientFactory.withBearerAuth(baseClient, BearerAuth.of(bearerToken))
                .get()
                .uri("/v1/bearer-check")
                .retrieve()
                .body(String.class);
        server.verify();
        assertThat(bearerResp).contains("OK");

        String logs = output.getAll();
        assertThat(logs)
                .contains("GenericRest Request: POST https://api.example.com/v1/basic-check")
                .contains("Authorization=[Basic [MASKED]]")
                .contains("GenericRest Request: GET https://api.example.com/v1/bearer-check")
                .contains("Authorization=[Bearer [MASKED]]")
                .contains("\"accessToken\":\"[MASKED]\"")
                .doesNotContain(basicSecret)
                .doesNotContain(expectedBasicHeader)
                .doesNotContain(bearerToken)
                .doesNotContain("secret_token_in_body");
    }

    /**
     * XML 미디어 타입 옵션, 공통 기본 헤더({@code WP-Api-Version}), 동적 Base URL 오버라이드,
     * XML 민감 태그({@code cardNumber}, {@code cvc}) 및 {@code X-Api-Key} 헤더 마스킹을 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void xmlClientAppliesDefaultHeadersOverridesBaseUrlAndMasksXmlAndApiKeyHeader(CapturedOutput output) {
        AtomicReference<MockRestServiceServer> serverRef = new AtomicReference<>();
        RestClientCustomizer mockCustomizer = builder -> serverRef.set(MockRestServiceServer.bindTo(builder).build());

        SensitiveDataMasker masker = SensitiveDataMasker.standard()
                .withSensitiveFields("customSecretTag");
        RestClientOptions options = RestClientOptions.xml(
                "XmlSample",
                "https://default.example.com",
                Duration.ofSeconds(5),
                Duration.ofSeconds(15),
                masker
        ).withDefaultHeaders(Map.of("WP-Api-Version", "2024-06-01"));

        RestClient baseClient = RestClientFactory.createClient(options, List.of(mockCustomizer));
        MockRestServiceServer server = serverRef.get();

        String xmlRequest = "<order><cardNumber>4111111111111111</cardNumber><cvc>123</cvc>"
                + "<customSecretTag>top_secret_xml</customSecretTag></order>";
        server.expect(requestTo("https://tenant1.api.checkout.com/jsp/paymentService.jsp"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andExpect(header("X-Api-Key", "api_key_secret_xyz"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_XML))
                .andRespond(withSuccess("<reply><ok/></reply>", MediaType.TEXT_XML));

        RestClient tenantClient = RestClientFactory.withAuth(
                baseClient,
                HeaderAuth.of("X-Api-Key", "api_key_secret_xyz"),
                "https://tenant1.api.checkout.com"
        );
        String xmlResponse = tenantClient.post()
                .uri("/jsp/paymentService.jsp")
                .body(xmlRequest)
                .retrieve()
                .body(String.class);

        server.verify();
        assertThat(xmlResponse).contains("<ok/>");

        String logs = output.getAll();
        assertThat(logs)
                .contains("XmlSample Request: POST https://tenant1.api.checkout.com/jsp/paymentService.jsp")
                .contains("X-Api-Key=[[MASKED]]")
                .contains("<cardNumber>[MASKED]</cardNumber>")
                .contains("<cvc>[MASKED]</cvc>")
                .contains("<customSecretTag>[MASKED]</customSecretTag>")
                .doesNotContain("4111111111111111")
                .doesNotContain("api_key_secret_xyz")
                .doesNotContain("top_secret_xml");
    }

    /**
     * Form-UrlEncoded 요청/JSON 응답 옵션, {@code Stripe-Version} 기본 헤더 및
     * 중첩 브래킷 폼 파라미터·쿼리/응답 {@code client_secret} 마스킹을 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void formUrlEncodedClientAppliesStripeVersionHeaderAndMasksFormBracketFieldsAndClientSecret(CapturedOutput output) {
        AtomicReference<MockRestServiceServer> serverRef = new AtomicReference<>();
        RestClientCustomizer mockCustomizer = builder -> serverRef.set(MockRestServiceServer.bindTo(builder).build());

        RestClientOptions options = RestClientOptions.formUrlEncoded(
                "StripeSample",
                "https://api.stripe.com",
                Duration.ofSeconds(5),
                Duration.ofSeconds(20),
                SensitiveDataMasker.standard()
        ).withDefaultHeaders(Map.of("Stripe-Version", "2026-12-16.endive"));

        RestClient baseClient = RestClientFactory.createClient(options, List.of(mockCustomizer));
        MockRestServiceServer server = serverRef.get();

        MultiValueMap<String, String> formBody = new LinkedMultiValueMap<>();
        formBody.add("amount", "2000");
        formBody.add("currency", "usd");
        formBody.add("payment_method_data[card][number]", "4242424242424242");
        formBody.add("payment_method_data[card][cvc]", "123");

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents?client_secret=pi_1_secret_query"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Stripe-Version", "2026-12-16.endive"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_test_51abc"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andRespond(withSuccess(
                        "{\"id\":\"pi_1\",\"client_secret\":\"pi_1_secret_body\",\"status\":\"succeeded\"}",
                        MediaType.APPLICATION_JSON
                ));

        String response = RestClientFactory.withBearerAuth(baseClient, BearerAuth.of("sk_test_51abc"))
                .post()
                .uri("/v1/payment_intents?client_secret=pi_1_secret_query")
                .body(formBody)
                .retrieve()
                .body(String.class);

        server.verify();
        assertThat(response).contains("pi_1");

        String logs = output.getAll();
        assertThat(logs)
                .contains("StripeSample Request: POST https://api.stripe.com/v1/payment_intents?client_secret=[MASKED]")
                .contains("Authorization=[Bearer [MASKED]]")
                .contains("payment_method_data%5Bcard%5D%5Bnumber%5D=[MASKED]")
                .contains("payment_method_data%5Bcard%5D%5Bcvc%5D=[MASKED]")
                .contains("\"client_secret\":\"[MASKED]\"")
                .doesNotContain("4242424242424242")
                .doesNotContain("pi_1_secret_query")
                .doesNotContain("pi_1_secret_body")
                .doesNotContain("sk_test_51abc");
    }

    /**
     * 커스텀 URI 패턴이 등록된 {@link SensitiveDataMasker}가 전송 오류 로그와
     * {@link ExternalTransportException}의 2단계 중첩 {@code cause}·{@code suppressed} 예외를
     * 모두 검사해 민감정보 포함 시 {@code cause}를 안전하게 제거하는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void customMaskerMasksTransportLogsAndStripsNestedOrSuppressedSensitiveCauses(CapturedOutput output) {
        SensitiveDataMasker customMasker = SensitiveDataMasker.standard()
                .withUriPattern(Pattern.compile("(/tokens/)([^/?#]+)"), "$1[MASKED]");

        Throwable deepSensitive = new IOException("failed on /tokens/tok_secret_nested");
        Throwable wrapper = new IllegalStateException("wrapper error", deepSensitive);
        ExternalTransportException nestedEx = new ExternalTransportException(
                "charge",
                "error calling /tokens/tok_secret_nested",
                wrapper,
                customMasker
        );
        assertThat(nestedEx.getMessage())
                .contains("/tokens/[MASKED]")
                .doesNotContain("tok_secret_nested");
        assertThat(nestedEx.getCause()).isNull();

        Throwable safeRoot = new IOException("connection reset");
        safeRoot.addSuppressed(new IOException("suppressed /tokens/tok_secret_supp"));
        ExternalTransportException suppressedEx = new ExternalTransportException(
                "charge",
                "transport failed",
                safeRoot,
                customMasker
        );
        assertThat(suppressedEx.getCause()).isNull();

        AtomicReference<MockRestServiceServer> serverRef = new AtomicReference<>();
        RestClientCustomizer mockCustomizer = builder -> serverRef.set(MockRestServiceServer.bindTo(builder).build());
        RestClient baseClient = RestClientFactory.createClient(
                RestClientOptions.of(
                        "CustomMaskClient",
                        "https://api.example.com",
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(10),
                        customMasker
                ),
                List.of(mockCustomizer)
        );
        MockRestServiceServer server = serverRef.get();
        server.expect(requestTo("https://api.example.com/tokens/tok_live_999"))
                .andRespond(withException(new IOException("boom /tokens/tok_live_999")));

        assertThatThrownBy(() -> RestClientSupport.execute(
                () -> baseClient.get().uri("/tokens/tok_live_999").retrieve().body(String.class),
                ex -> new ExternalTransportException("getToken", ex.getMessage(), ex.getCause(), customMasker)
        ))
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage()).contains("/tokens/[MASKED]").doesNotContain("tok_live_999");
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
        assertThat(output.getAll())
                .contains("CustomMaskClient Transport Error: GET https://api.example.com/tokens/[MASKED]")
                .doesNotContain("tok_live_999");
    }

    /**
     * {@link RestClientSupport#applyHeaderIfHasText(HttpHeaders, String, String)}가
     * CRLF 제어문자가 포함된 헤더 값을 차단하고 정상 값만 설정하는지 검증합니다.
     */
    @Test
    void applyHeaderIfHasTextRejectsCrlfInjectionAndIgnoresBlankValues() {
        HttpHeaders headers = new HttpHeaders();
        RestClientSupport.applyHeaderIfHasText(headers, "Idempotency-Key", "  ");
        assertThat(headers.containsKey("Idempotency-Key")).isFalse();

        RestClientSupport.applyHeaderIfHasText(headers, "Idempotency-Key", "key-001");
        assertThat(headers.getFirst("Idempotency-Key")).isEqualTo("key-001");

        assertThatThrownBy(() -> RestClientSupport.applyHeaderIfHasText(headers, "Idempotency-Key", "bad\r\nX-Inject: 1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RestClientSupport.applyHeaderIfHasText(headers, " ", "val"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * {@link PathSegmentValidator#requireSafe(String, String)}가 안전한 세그먼트는 그대로 반환하고
     * 경로 탐색({@code ..}), 구분자({@code /}, {@code \}), 공백·제어문자를 거부하는지 검증합니다.
     */
    @Test
    void pathSegmentValidatorRejectsUnsafeSegmentsAndReturnsValidOnes() {
        assertThat(PathSegmentValidator.requireSafe("ORD-2026-0001", "orderId"))
                .isEqualTo("ORD-2026-0001");

        assertThatThrownBy(() -> PathSegmentValidator.requireSafe(null, "orderId"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PathSegmentValidator.requireSafe("  ", "orderId"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PathSegmentValidator.requireSafe("../orders", "orderId"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PathSegmentValidator.requireSafe("a/b", "paymentKey"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PathSegmentValidator.requireSafe("a\\b", "billingKey"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PathSegmentValidator.requireSafe("ord 1", "orderId"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
