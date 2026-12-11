package com.nebp.pginterface.v2.core.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * 코어 HTTP 인프라({@link RestClientFactory}, {@link RestClientOptions}, {@link BasicAuth},
 * {@link BearerAuth}, {@link PathSegmentValidator})의 생성·검증·동적 인증 적용 및
 * 스킴별 마스킹 로깅 동작을 검증하는 단위 테스트입니다.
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
     * {@link RestClientOptions}가 빈 클라이언트명, 잘못된 URL 스킴 및 0 이하 타임아웃을 거부하는지 검증합니다.
     */
    @Test
    void restClientOptionsValidatesClientNameBaseUrlAndPositiveTimeouts() {
        RestClientOptions valid = RestClientOptions.of(
                "SamplePG",
                "https://api.example.com",
                Duration.ofSeconds(3),
                Duration.ofSeconds(10)
        );
        assertThat(valid.clientName()).isEqualTo("SamplePG");
        assertThat(valid.uriMasker()).isNotNull();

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

        String basicResp = RestClientFactory.withBasicAuth(baseClient, basicSecret)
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

        String bearerResp = RestClientFactory.withBearerAuth(baseClient, bearerToken)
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
