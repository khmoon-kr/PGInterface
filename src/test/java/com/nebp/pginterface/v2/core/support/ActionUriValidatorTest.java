package com.nebp.pginterface.v2.core.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import org.springframework.web.client.RestClient;

/**
 * {@link ActionUriValidator}의 동일 Origin·허용 HTTPS 도메인 검증, 사전 퍼센트 인코딩 보존,
 * 경로 탐색 차단 및 {@link RestClient#uri(URI)} 연동 동작을 검증하는 단위 테스트입니다.
 */
@ExtendWith(OutputCaptureExtension.class)
class ActionUriValidatorTest {

    /**
     * 동일 Origin의 사전 퍼센트 인코딩 토큰({@code %3D%3D}, {@code %3A}, {@code %2B}, {@code %2F})과
     * 단일 세그먼트 내부의 {@code ..} 문자열, 기본 포트({@code 443}) 정규화를 손실 없이 통과시키는지 검증합니다.
     */
    @Test
    void requireSameOriginPreservesPreEncodedHateoasTokenAndNormalizesDefaultPort() {
        String preEncoded = "https://try.access.worldpay.com/api/payments/"
                + "eyJrIjoiazNhYjYzMiJ9%3D%3D..sN%3Ag8wd%2BbPx%2F1/3dsDeviceData";

        URI validated = ActionUriValidator.requireSameOrigin(
                preEncoded,
                "https://try.access.worldpay.com",
                "supply3dsDeviceDataHref"
        );
        assertThat(validated.toString()).isEqualTo(preEncoded);

        String withDefaultPort = "https://access.worldpay.com:443/api/payments/abc/settlements";
        URI portValidated = ActionUriValidator.requireSameOrigin(
                withDefaultPort,
                "https://access.worldpay.com",
                "settleHref"
        );
        assertThat(portValidated.toString()).isEqualTo(withDefaultPort);

        String httpDefaultPort = "http://mock.example.com/api/payments/abc";
        URI httpValidated = ActionUriValidator.requireSameOrigin(
                httpDefaultPort,
                "http://mock.example.com:80",
                "queryHref"
        );
        assertThat(httpValidated.toString()).isEqualTo(httpDefaultPort);
    }

    /**
     * {@code /}로 시작하는 Origin 상대 경로와 사전 인코딩된 쿼리 파라미터를
     * 기준 Base URL에 재인코딩 없이 결합하는지 검증합니다.
     */
    @Test
    void requireSameOriginResolvesOriginRelativePathWithoutReencoding() {
        String relativeHref = "/api/payments/eyJrIjoxfQ%3D%3D/3dsChallenges?foo=bar%2B1";
        URI resolved = ActionUriValidator.requireSameOrigin(
                relativeHref,
                "https://try.access.worldpay.com/ignored-base-path",
                "complete3dsChallengeHref"
        );

        assertThat(resolved.toString())
                .isEqualTo("https://try.access.worldpay.com/api/payments/eyJrIjoxfQ%3D%3D/3dsChallenges?foo=bar%2B1");
    }

    /**
     * 허용 HTTPS 도메인 집합({@code access.worldpay.com})의 서브도메인은 통과시키고,
     * HTTP 다운그레이드·비표준 포트·유사 호스트·단일 레이블 도메인 등은 차단하는지 검증합니다.
     */
    @Test
    void requireAllowedUriAcceptsHttpsSubdomainsAndRejectsDisallowedOrigins() {
        Set<String> allowed = Set.of("access.worldpay.com");
        String subdomainHref = "https://api.access.worldpay.com/api/payments/abc/settlements";
        URI validated = ActionUriValidator.requireAllowedUri(
                subdomainHref,
                "https://access.worldpay.com",
                allowed,
                "settleHref"
        );
        assertThat(validated.toString()).isEqualTo(subdomainHref);

        assertThatThrownBy(() -> ActionUriValidator.requireAllowedUri(
                "http://api.access.worldpay.com/api/payments/abc/settlements",
                "https://access.worldpay.com",
                allowed,
                "settleHref"
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> ActionUriValidator.requireAllowedUri(
                "https://api.access.worldpay.com:8443/api/payments/abc/settlements",
                "https://access.worldpay.com",
                allowed,
                "settleHref"
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> ActionUriValidator.requireAllowedUri(
                "https://evil-access.worldpay.com/api/payments/abc/settlements",
                "https://access.worldpay.com",
                allowed,
                "settleHref"
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> ActionUriValidator.requireAllowedUri(
                "https://access.worldpay.com.evil.com/api/payments/abc/settlements",
                "https://access.worldpay.com",
                allowed,
                "settleHref"
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> ActionUriValidator.requireAllowedUri(
                "https://evil.example.com/api/payments/abc/settlements",
                "https://access.worldpay.com",
                allowed,
                "settleHref"
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> ActionUriValidator.requireAllowedUri(
                "https://evil.com/api/payments/abc/settlements",
                "https://access.worldpay.com",
                Set.of("com"),
                "settleHref"
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> ActionUriValidator.requireAllowedUri(
                "https://api.access.worldpay.com/api/payments/abc/settlements",
                "http://access.worldpay.com",
                allowed,
                "settleHref"
        )).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * {@code userInfo}, {@code fragment}, 점 세그먼트 경로 탐색({@code ..}, {@code %2e%2e}, {@code %2E.}),
     * 스킴 상대 URL, 백슬래시, 공백·CRLF 및 빈 입력값을 즉시 거부하는지 검증합니다.
     */
    @Test
    void requireSameOriginRejectsUnsafeStructuresAndPathTraversal() {
        String baseUrl = "https://access.worldpay.com";
        List<String> invalidInputs = List.of(
                "https://user:pass@access.worldpay.com/api/payments/abc",
                "https://access.worldpay.com/api/payments/abc#frag",
                "https://access.worldpay.com/api/payments/../admin",
                "https://access.worldpay.com/api/payments/%2e%2e/admin",
                "https://access.worldpay.com/api/%2E./admin",
                "https://access.worldpay.com/api/./payments",
                "//evil.com/api/payments/abc",
                "api/payments/abc",
                "https://access.worldpay.com/api\\payments/abc",
                "https://access.worldpay.com/api/payments/a b",
                "https://access.worldpay.com/api/payments/abc\r\nX-Inject:1",
                "   "
        );

        for (String invalid : invalidInputs) {
            assertThatThrownBy(() -> ActionUriValidator.requireSameOrigin(invalid, baseUrl, "actionHref"))
                    .as("Expected rejection for: %s", invalid)
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> ActionUriValidator.requireSameOrigin(null, baseUrl, "actionHref"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * 검증된 HATEOAS 액션 링크를 {@link RestClient}의 {@code .uri(URI)}로 호출할 때
     * 이중 퍼센트 인코딩 없이 원문 그대로 전송되고, 로깅 인터셉터에서는 민감 경로와 인증 헤더가
     * 마스킹되는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void restClientUriCallSendsPreEncodedLinkVerbatimAndMasksSensitivePathInLogs(CapturedOutput output) {
        AtomicReference<MockRestServiceServer> serverRef = new AtomicReference<>();
        RestClientCustomizer mockCustomizer = builder -> serverRef.set(MockRestServiceServer.bindTo(builder).build());

        SensitiveDataMasker masker = SensitiveDataMasker.standard()
                .withUriPattern(Pattern.compile("(/api/payments/)([^/?#]+)"), "$1[MASKED]");
        RestClientOptions options = RestClientOptions.of(
                "HateoasSample",
                "https://try.access.worldpay.com",
                Duration.ofSeconds(5),
                Duration.ofSeconds(15),
                masker
        ).withDefaultHeaders(Map.of("WP-Api-Version", "2024-06-01"));

        RestClient baseClient = RestClientFactory.createClient(options, List.of(mockCustomizer));
        MockRestServiceServer server = serverRef.get();

        String rawLinkData = "eyJrIjoxfQ%3D%3D.sN%3A1%2B2%2F3";
        String actionHref = "https://try.access.worldpay.com/api/payments/" + rawLinkData + "/3dsDeviceData";
        URI validatedUri = ActionUriValidator.requireAllowedUri(
                actionHref,
                "https://try.access.worldpay.com",
                Set.of("access.worldpay.com"),
                "supply3dsDeviceDataHref"
        );

        String expectedBasic = "Basic " + Base64.getEncoder()
                .encodeToString("wp_user:wp_pass_secret".getBytes(StandardCharsets.UTF_8));
        server.expect(requestTo(validatedUri))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasic))
                .andExpect(content().json("{\"collectionReference\":\"ddc-session-1\"}"))
                .andRespond(withSuccess("{\"outcome\":\"authorized\"}", MediaType.APPLICATION_JSON));

        String response = RestClientFactory.withBasicAuth(baseClient, BasicAuth.of("wp_user", "wp_pass_secret"))
                .post()
                .uri(validatedUri)
                .body("{\"collectionReference\":\"ddc-session-1\"}")
                .retrieve()
                .body(String.class);

        server.verify();
        assertThat(response).contains("authorized");
        assertThat(output.getAll())
                .contains("HateoasSample Request: POST https://try.access.worldpay.com/api/payments/[MASKED]/3dsDeviceData")
                .contains("Authorization=[Basic [MASKED]]")
                .doesNotContain(rawLinkData)
                .doesNotContain("%253D")
                .doesNotContain("wp_pass_secret");
    }
}
