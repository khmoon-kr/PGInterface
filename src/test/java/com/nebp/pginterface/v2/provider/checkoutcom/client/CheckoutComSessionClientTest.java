package com.nebp.pginterface.v2.provider.checkoutcom.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComProperties;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComRestClientConfig;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComApiException;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComTransportException;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComAddressInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBillingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComCustomerInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComThreeDsOption;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionCompleteRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionCreateRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionSubmitRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComSessionResponse;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComSessionSubmitResponse;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * {@link CheckoutComSessionClient}와 {@link CheckoutComRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(CheckoutComSessionClient.class)
@Import(CheckoutComRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.checkoutcom.base-url=https://api.checkout.com"
})
@ExtendWith(OutputCaptureExtension.class)
class CheckoutComSessionClientTest {

    private static final BearerAuth STORE_A_AUTH = BearerAuth.of("sk_live_store_a_secret_key_9911");
    private static final BearerAuth STORE_B_AUTH = BearerAuth.of("sk_sbox_store_b_secret_key_2233");

    @Autowired
    private CheckoutComSessionClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 테넌트 서브도메인({@code https://acme-kr.api.checkout.com}) 뷰에서 Flow 세션 생성 시
     * {@code BearerAuth}, {@code Cko-Idempotency-Key} 헤더 및 요청 JSON이 전송되고
     * {@code payment_session_secret}과 {@code payment_session_token}이 로그와 {@code toString()}에서
     * 완전히 마스킹되는지 검증합니다.
     */
    @Test
    void createSessionUsesTenantSubdomainAndMasksSessionSecretAndToken(CapturedOutput output) {
        String rawSessionSecret = "pss_9823241e-2cec-4c98-b23d-7b29ow4e2e34";
        String rawSessionToken = "YmFzZTY0:eyJpZCI6InBzXzJVbjZJNmxScElBaUlFd1FJeXhXVm5WOUNxUSJ9";

        String responseJson = """
                {
                  "id": "ps_2Un6I6lRpIAiIEwQIyxWVnV9CqQ",
                  "payment_session_secret": "%s",
                  "payment_session_token": "%s",
                  "_links": {
                    "self": {
                      "href": "https://acme-kr.api.checkout.com/payment-sessions/ps_2Un6I6lRpIAiIEwQIyxWVnV9CqQ"
                    }
                  },
                  "futureField": "ignored"
                }
                """.formatted(rawSessionSecret, rawSessionToken);

        server.expect(requestTo("https://acme-kr.api.checkout.com/payment-sessions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_live_store_a_secret_key_9911"))
                .andExpect(header("Cko-Idempotency-Key", "cko-idem-session-01"))
                .andExpect(jsonPath("$.amount").value(1000))
                .andExpect(jsonPath("$.currency").value("GBP"))
                .andExpect(jsonPath("$.reference").value("ORD-123A"))
                .andExpect(jsonPath("$.display_name").value("NEBP Global Store"))
                .andExpect(jsonPath("$.billing.address.country").value("GB"))
                .andExpect(jsonPath("$.customer.email").value("jia.tsang@example.com"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        CheckoutComSessionCreateRequest request = new CheckoutComSessionCreateRequest(
                1000L,
                "GBP",
                new CheckoutComBillingInfo(new CheckoutComAddressInfo(null, null, null, null, null, "GB"), null),
                "https://pay.example.com/success",
                "https://pay.example.com/failure",
                "ORD-123A",
                null,
                "NEBP Global Store",
                "pc_channel_01",
                new CheckoutComCustomerInfo(null, "jia.tsang@example.com", "Jia Tsang", null),
                null,
                null,
                null,
                true,
                null,
                CheckoutComThreeDsOption.ofEnabled(true),
                null,
                null,
                null,
                null,
                "en-GB",
                null,
                null
        );

        CheckoutComSessionResponse response = client
                .withBaseUrl(CheckoutComProperties.liveBaseUrl("acme-kr"))
                .createSession(STORE_A_AUTH, request, "cko-idem-session-01");
        server.verify();

        assertThat(response.id()).isEqualTo("ps_2Un6I6lRpIAiIEwQIyxWVnV9CqQ");
        assertThat(response.paymentSessionSecret()).isEqualTo(rawSessionSecret);
        assertThat(response.paymentSessionToken()).isEqualTo(rawSessionToken);
        assertThat(response.toString())
                .doesNotContain(rawSessionSecret)
                .doesNotContain(rawSessionToken);
        assertThat(STORE_A_AUTH.toString()).doesNotContain("sk_live_store_a_secret_key_9911");

        String logs = output.getAll();
        assertThat(logs)
                .doesNotContain("sk_live_store_a_secret_key_9911")
                .doesNotContain(rawSessionSecret)
                .doesNotContain(rawSessionToken);
    }

    /**
     * 기존 세션 제출({@code POST /payment-sessions/{id}/submit}) 및 초기 세션 없는 즉시 완료
     * ({@code POST /payment-sessions/complete}) 호출 시 {@code session_data}와 반환된
     * {@code payment_session_secret}이 마스킹되고 3DS·리다이렉트 {@code action}이 역직렬화되는지 검증합니다.
     */
    @Test
    void submitAndCompleteSessionMaskSessionDataAndParseActionRequiredResponse(CapturedOutput output) {
        String rawSubmitSessionData = "flow_submit_secret_session_data_payload_111";
        String rawCompleteSessionData = "flow_complete_secret_session_data_payload_222";
        String rawCompleteSecret = "pss_complete_secret_445566";

        String submitResponseJson = """
                {
                  "id": "pay_f2ws3hn4ijquzbytp3v5lsfxge",
                  "status": "Action Required",
                  "type": "card",
                  "action": {
                    "type": "3ds",
                    "url": "https://3ds2.checkout.com/interceptor/sid_y3oqhf46pyzuxjbcn2giaqnb44"
                  }
                }
                """;

        String completeResponseJson = """
                {
                  "id": "pay_mbabizu24mvu3mela5njyhpit4",
                  "status": "Action Required",
                  "type": "alipay_cn",
                  "action": {
                    "type": "redirect",
                    "url": "https://third-party-provider.com/ui"
                  },
                  "payment_session_id": "ps_2Un6I6lRpIAiIEwQIyxWVnV9CqQ",
                  "payment_session_secret": "%s"
                }
                """.formatted(rawCompleteSecret);

        server.expect(requestTo("https://api.checkout.com/payment-sessions/ps_session_01/submit"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_live_store_a_secret_key_9911"))
                .andExpect(jsonPath("$.session_data").value(rawSubmitSessionData))
                .andExpect(jsonPath("$.3ds.enabled").value(true))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(submitResponseJson));

        server.expect(requestTo("https://store-b.api.sandbox.checkout.com/payment-sessions/complete"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_sbox_store_b_secret_key_2233"))
                .andExpect(header("Cko-Idempotency-Key", "cko-idem-complete-02"))
                .andExpect(jsonPath("$.session_data").value(rawCompleteSessionData))
                .andExpect(jsonPath("$.amount").value(1000))
                .andExpect(jsonPath("$.currency").value("HKD"))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(completeResponseJson));

        CheckoutComSessionSubmitRequest submitRequest = new CheckoutComSessionSubmitRequest(
                rawSubmitSessionData, null, null, null, null, null, null, null,
                null, null, null, CheckoutComThreeDsOption.ofEnabled(true), null, null, null, null, null
        );
        CheckoutComSessionSubmitResponse submitResult =
                client.submitSession(STORE_A_AUTH, "ps_session_01", submitRequest, null);

        CheckoutComSessionCompleteRequest completeRequest = new CheckoutComSessionCompleteRequest(
                rawCompleteSessionData,
                1000L,
                "HKD",
                new CheckoutComBillingInfo(new CheckoutComAddressInfo("Home", null, "Shanghai", null, null, "CN"), null),
                "https://pay.example.com/success",
                "https://pay.example.com/failure",
                "ORD-HK-01",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        CheckoutComSessionSubmitResponse completeResult = client
                .withBaseUrl(CheckoutComProperties.sandboxBaseUrl("store-b"))
                .completeSession(STORE_B_AUTH, completeRequest, "cko-idem-complete-02");
        server.verify();

        assertThat(submitResult.id()).isEqualTo("pay_f2ws3hn4ijquzbytp3v5lsfxge");
        assertThat(submitResult.status()).isEqualTo("Action Required");
        assertThat(submitResult.action().type()).isEqualTo("3ds");
        assertThat(completeResult.paymentSessionId()).isEqualTo("ps_2Un6I6lRpIAiIEwQIyxWVnV9CqQ");
        assertThat(completeResult.paymentSessionSecret()).isEqualTo(rawCompleteSecret);

        assertThat(submitRequest.toString()).doesNotContain(rawSubmitSessionData);
        assertThat(completeRequest.toString()).doesNotContain(rawCompleteSessionData);
        assertThat(completeResult.toString()).doesNotContain(rawCompleteSecret);

        String logs = output.getAll();
        assertThat(logs)
                .doesNotContain(rawSubmitSessionData)
                .doesNotContain(rawCompleteSessionData)
                .doesNotContain(rawCompleteSecret)
                .doesNotContain("sk_sbox_store_b_secret_key_2233");
    }

    /**
     * 허용되지 않은 외부 도메인·HTTP 스킴·하위 경로 Base URL 오버라이드 및 {@code sessionId} 경로 탐색이
     * HTTP 호출 전에 즉시 차단(SSRF·인증 토큰 유출 방지)되는지 검증합니다.
     */
    @Test
    void rejectsUntrustedBaseUrlOverridesInvalidSubdomainAndPathTraversalBeforeHttpCall() {
        assertThatThrownBy(() -> client.withBaseUrl("https://evil.example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("baseUrlOverride");

        assertThatThrownBy(() -> client.withBaseUrl("http://acme.api.checkout.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("baseUrlOverride");

        assertThatThrownBy(() -> client.withBaseUrl("https://acme.api.checkout.com/custom-prefix"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("baseUrlOverride");

        assertThatThrownBy(() -> CheckoutComProperties.liveBaseUrl("evil.com/path"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("subdomainPrefix");

        assertThatThrownBy(() -> client.submitSession(
                STORE_A_AUTH,
                "../payments",
                CheckoutComSessionSubmitRequest.ofSessionData("secret_data"),
                null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sessionId");

        server.verify();
    }

    /**
     * 본문 없는 401 응답 시 {@code Cko-Request-Id} 헤더를 보존한 {@link CheckoutComApiException}으로,
     * 타임아웃 시 민감 텍스트가 제거된 {@link CheckoutComTransportException}으로 변환되는지 검증합니다.
     */
    @Test
    void mapsEmpty401WithHeaderRequestIdAndSanitizesTimeoutCause() {
        server.expect(requestTo("https://api.checkout.com/payment-sessions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .header("Cko-Request-Id", "req-unauth-401"));

        CheckoutComSessionSubmitRequest submitRequest =
                CheckoutComSessionSubmitRequest.ofSessionData("raw_session_secret_999");

        CheckoutComSessionCreateRequest createRequest = new CheckoutComSessionCreateRequest(
                500L, "USD", null, "https://example.com/ok", "https://example.com/fail",
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> client.createSession(STORE_A_AUTH, createRequest, null))
                .isInstanceOf(CheckoutComApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    CheckoutComApiException apiEx = (CheckoutComApiException) ex;
                    assertThat(apiEx.getHttpStatus().value()).isEqualTo(401);
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.getRequestId()).isEqualTo("req-unauth-401");
                });

        server.reset();
        server.expect(requestTo("https://api.checkout.com/payment-sessions/ps_timeout_1/submit"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException(
                            "Read timed out with payload {\"session_data\":\"raw_session_secret_999\"}");
                });

        assertThatThrownBy(() -> client.submitSession(STORE_A_AUTH, "ps_timeout_1", submitRequest, null))
                .isInstanceOf(CheckoutComTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("[MASKED]")
                            .doesNotContain("raw_session_secret_999");
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }
}
