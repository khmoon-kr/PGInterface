package com.nebp.pginterface.playground;

import static org.assertj.core.api.Assertions.assertThat;

import com.nebp.pginterface.playground.catalog.CatalogModels.ApiEndpointSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PathParamSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PayloadPresetSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import com.nebp.pginterface.playground.execution.PlaygroundExecutionService;
import com.nebp.pginterface.playground.execution.PlaygroundExecutionService.ResolvedTarget;
import com.nebp.pginterface.playground.execution.PlaygroundModels.AuthInput;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteCommand;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * 플레이그라운드 웹 서버의 정적 UI, 6개 PG · 62개 API 카탈로그 및 전체 프리셋의
 * 실제 {@code com.nebp.pginterface.v2} SDK End-to-End 실행·마스킹·예외 분기·환경 라우팅을 전수 검증하는 통합 테스트입니다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PgPlaygroundIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private PlaygroundExecutionService executionService;

    @Test
    void servesIndexHtmlAndExecutesAll94ApisAndAllPresetsEndToEnd() {
        ResponseEntity<String> indexPage = restTemplate.getForEntity("/", String.class);
        assertThat(indexPage.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(indexPage.getBody()).contains("PGInterface E2E API Playground");

        ResponseEntity<List<PgProviderSpec>> catalogResp = restTemplate.exchange(
                "/api/playground/catalog",
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<>() {
                }
        );
        assertThat(catalogResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<PgProviderSpec> catalog = catalogResp.getBody();
        assertThat(catalog).hasSize(8);

        Set<String> urlSeparatedPgs = Set.of("naverpay", "paypal", "worldpayaccess", "worldpaywpg", "checkoutcom");
        int totalApis = 0;
        for (PgProviderSpec pg : catalog) {
            assertThat(pg.separateEnvironmentUrls())
                    .as("separateEnvironmentUrls flag for %s", pg.id())
                    .isEqualTo(urlSeparatedPgs.contains(pg.id()));
            String extraHeader = switch (pg.id()) {
                case "stripe" -> "acct_1ConnectTest";
                case "naverpay" -> "chain_group_kr_01";
                case "paypal" -> "EBP_MP_BN_CODE";
                default -> "";
            };
            AuthInput auth = new AuthInput(
                    pg.defaultMockUsername(),
                    pg.defaultMockPassword(),
                    pg.defaultMockBearerToken(),
                    extraHeader
            );

            for (ApiEndpointSpec api : pg.apis()) {
                totalApis++;
                assertThat(api.docLinks())
                        .as(api.id() + " must provide official PG documentation links")
                        .isNotEmpty();
                assertThat(api.docLinks()).allMatch(link -> link.url().startsWith("https://"));

                Map<String, String> pathParams = new LinkedHashMap<>();
                for (PathParamSpec pp : api.pathParams()) {
                    pathParams.put(pp.name(), pp.defaultValue());
                }

                List<PayloadPresetSpec> presets = api.hasRequestBody() && !api.presets().isEmpty()
                        ? api.presets()
                        : List.of(new PayloadPresetSpec("none", "none", "", null));

                for (PayloadPresetSpec preset : presets) {
                    PlaygroundExecuteCommand cmd = new PlaygroundExecuteCommand(
                            pg.id(),
                            api.id(),
                            "MOCK",
                            "SUCCESS",
                            null,
                            auth,
                            pathParams,
                            api.supportsIdempotency() ? "idem-e2e-" + api.id() : null,
                            api.extraParamPlaceholder(),
                            preset.json()
                    );

                    ResponseEntity<PlaygroundExecuteResult> execResp =
                            restTemplate.postForEntity("/api/playground/execute", cmd, PlaygroundExecuteResult.class);
                    assertThat(execResp.getStatusCode()).isEqualTo(HttpStatus.OK);
                    PlaygroundExecuteResult result = execResp.getBody();
                    assertThat(result).isNotNull();
                    assertThat(result.outcomeType())
                            .as("Execution failed for %s (preset=%s): %s", api.id(), preset.id(), result.summaryMessage())
                            .isEqualTo("SUCCESS");
                    assertThat(result.responseJson()).isNotNull();
                    assertThat(result.sdkMaskedLogs()).isNotEmpty();
                    assertThat(result.capturedMockWire()).isNotNull();

                    // Verify Worldpay WPG native XML editor presets & formatted XML response
                    if ("worldpaywpg".equals(pg.id())) {
                        assertThat(preset.xml())
                                .as("WPG preset %s/%s must provide native XML", api.id(), preset.id())
                                .isNotBlank()
                                .startsWith("<?xml");
                        assertThat(result.rawResponseXml())
                                .contains("<paymentService")
                                .contains("<reply>");

                        PlaygroundExecuteCommand xmlCmd = new PlaygroundExecuteCommand(
                                pg.id(),
                                api.id(),
                                "MOCK",
                                "SUCCESS",
                                null,
                                auth,
                                pathParams,
                                api.supportsIdempotency() ? "idem-xml-" + api.id() : null,
                                api.extraParamPlaceholder(),
                                preset.xml()
                        );
                        ResponseEntity<PlaygroundExecuteResult> xmlExecResp =
                                restTemplate.postForEntity("/api/playground/execute", xmlCmd, PlaygroundExecuteResult.class);
                        assertThat(xmlExecResp.getStatusCode()).isEqualTo(HttpStatus.OK);
                        PlaygroundExecuteResult xmlResult = xmlExecResp.getBody();
                        assertThat(xmlResult).isNotNull();
                        assertThat(xmlResult.outcomeType())
                                .as("Native XML execution failed for %s (preset=%s): %s",
                                        api.id(), preset.id(), xmlResult.summaryMessage())
                                .isEqualTo("SUCCESS");
                        assertThat(xmlResult.rawResponseXml())
                                .contains("<paymentService")
                                .contains("<reply>");
                    }
                    if ("worldpaywpg.authorize".equals(api.id()) && "card_3ds_flex".equals(preset.id())) {
                        assertThat(result.capturedMockWire().rawBody())
                                .contains("<paymentService version=\"1.4\"")
                                .contains("<cardNumber>[MASKED]</cardNumber>")
                                .doesNotContain("4444333322221111");
                    }
                    if ("stripe.createPaymentIntent".equals(api.id()) && "payment_element".equals(preset.id())) {
                        assertThat(result.capturedMockWire().contentType())
                                .contains("application/x-www-form-urlencoded");
                        assertThat(result.capturedMockWire().rawBody())
                                .contains("automatic_payment_methods%5Benabled%5D=true")
                                .contains("metadata%5Border_id%5D=ORD-STRIPE-20261227-01");
                        assertThat(result.dtoToString())
                                .contains("clientSecret=[MASKED]")
                                .doesNotContain("pi_3QxMockIntent01_secret_mockToken01");
                    }
                    if ("tosspayments.issueBillingKey".equals(api.id())) {
                        assertThat(result.dtoToString())
                                .contains("[MASKED]")
                                .doesNotContain("bill_mock_20261227_key01");
                    }
                    if ("naverpay.approveRegistration".equals(api.id())) {
                        assertThat(result.capturedMockWire().contentType())
                                .contains("application/x-www-form-urlencoded");
                        List<String> secretHeader = result.capturedMockWire().headers().entrySet().stream()
                                .filter(e -> "x-naver-client-secret".equalsIgnoreCase(e.getKey()))
                                .map(Map.Entry::getValue)
                                .findFirst()
                                .orElse(null);
                        assertThat(secretHeader).containsExactly("[MASKED]");
                        assertThat(result.capturedMockWire().rawBody())
                                .contains("tempReceiptId=[MASKED]")
                                .doesNotContain("TEMP_RCPT_20261228_SECRET_01");
                        assertThat(result.dtoToString())
                                .contains("recurrentId=[MASKED]")
                                .doesNotContain("20261228RE_MOCK_KEY_01");
                    }
                    if ("paypal.issueToken".equals(api.id()) && "sdk_v6_client_token".equals(preset.id())) {
                        assertThat(result.capturedMockWire().contentType())
                                .contains("application/x-www-form-urlencoded");
                        assertThat(result.capturedMockWire().rawBody())
                                .contains("response_type=client_token")
                                .contains("intent=sdk_init");
                        assertThat(result.dtoToString())
                                .contains("accessToken=[MASKED]")
                                .doesNotContain("A21AA_MOCK_PAYPAL_TOKEN_20261228");
                    }
                    if ("paypal.getPaymentToken".equals(api.id())) {
                        assertThat(result.capturedMockWire().path())
                                .isEqualTo("/v3/vault/payment-tokens/[MASKED]");
                        assertThat(result.dtoToString())
                                .contains("id=[MASKED]")
                                .doesNotContain("vault_pm_tok_mock_20261228");
                    }
                }
            }
        }
        assertThat(totalApis).isEqualTo(94);
    }

    @Test
    void resolvesLiveAndSandboxAndSubdomainEndpointsAcrossProviders() {
        ResolvedTarget ppSandbox = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("paypal", "paypal.createOrder", "LIVE", "SANDBOX", null, "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "pp1");
        assertThat(ppSandbox.resolvedEnvironment()).isEqualTo("SANDBOX");
        assertThat(ppSandbox.effectiveBaseUrl()).isEqualTo("https://api-m.sandbox.paypal.com");

        ResolvedTarget ppLive = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("paypal", "paypal.createOrder", "LIVE", "LIVE", null, "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "pp2");
        assertThat(ppLive.resolvedEnvironment()).isEqualTo("LIVE");
        assertThat(ppLive.effectiveBaseUrl()).isEqualTo("https://api-m.paypal.com");

        ResolvedTarget npaySandbox = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("naverpay", "naverpay.applyPayment", "LIVE", "SANDBOX", "partner-01", "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "np1");
        assertThat(npaySandbox.resolvedEnvironment()).isEqualTo("SANDBOX");
        assertThat(npaySandbox.subdomainPrefix()).isEqualTo("partner-01");
        assertThat(npaySandbox.effectiveBaseUrl()).isEqualTo("https://dev-pay.paygate.naver.com");

        ResolvedTarget npayLive = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("naverpay", "naverpay.applyPayment", "LIVE", "LIVE", null, "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "np2");
        assertThat(npayLive.resolvedEnvironment()).isEqualTo("LIVE");
        assertThat(npayLive.effectiveBaseUrl()).isEqualTo("https://pay.paygate.naver.com");

        ResolvedTarget wpSandbox = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("worldpayaccess", "worldpayaccess.createPayment", "LIVE", "SANDBOX", null, "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "t1");
        assertThat(wpSandbox.resolvedEnvironment()).isEqualTo("SANDBOX");
        assertThat(wpSandbox.effectiveBaseUrl()).isEqualTo("https://try.access.worldpay.com");

        ResolvedTarget wpLive = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("worldpayaccess", "worldpayaccess.createPayment", "LIVE", "LIVE", null, "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "t2");
        assertThat(wpLive.resolvedEnvironment()).isEqualTo("LIVE");
        assertThat(wpLive.effectiveBaseUrl()).isEqualTo("https://access.worldpay.com");

        ResolvedTarget wpgSandbox = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("worldpaywpg", "worldpaywpg.authorize", "LIVE", "SANDBOX", null, "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "t3");
        assertThat(wpgSandbox.resolvedEnvironment()).isEqualTo("SANDBOX");
        assertThat(wpgSandbox.effectiveBaseUrl()).isEqualTo("https://secure-test.worldpay.com");

        ResolvedTarget wpgLive = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("worldpaywpg", "worldpaywpg.authorize", "LIVE", "LIVE", null, "SUCCESS", null, null, Map.of(), null, null, "{}"),
                18080, "t4");
        assertThat(wpgLive.resolvedEnvironment()).isEqualTo("LIVE");
        assertThat(wpgLive.effectiveBaseUrl()).isEqualTo("https://secure.worldpay.com");

        ResolvedTarget ckoSandboxSub = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("checkoutcom", "checkoutcom.getPayment", "LIVE", "SANDBOX", "Store-KR", "SUCCESS", null, null, Map.of(), null, null, null),
                18080, "t5");
        assertThat(ckoSandboxSub.resolvedEnvironment()).isEqualTo("SANDBOX");
        assertThat(ckoSandboxSub.effectiveBaseUrl()).isEqualTo("https://store-kr.api.sandbox.checkout.com");

        ResolvedTarget ckoLiveSub = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("checkoutcom", "checkoutcom.getPayment", "LIVE", "LIVE", "Store-KR", "SUCCESS", null, null, Map.of(), null, null, null),
                18080, "t6");
        assertThat(ckoLiveSub.resolvedEnvironment()).isEqualTo("LIVE");
        assertThat(ckoLiveSub.effectiveBaseUrl()).isEqualTo("https://store-kr.api.checkout.com");

        ResolvedTarget stripeSingle = executionService.resolveTargetEndpoint(
                new PlaygroundExecuteCommand("stripe", "stripe.getPaymentIntent", "LIVE", null, null, "SUCCESS", null, null, Map.of(), null, null, null),
                18080, "t7");
        assertThat(stripeSingle.resolvedEnvironment()).isEqualTo("SINGLE");
        assertThat(stripeSingle.effectiveBaseUrl()).isEqualTo("https://api.stripe.com");

        // Fail-Fast block on untrusted CUSTOM baseUrl in LIVE mode without making external network requests
        PlaygroundExecuteCommand evilCustomCmd = new PlaygroundExecuteCommand(
                "worldpaywpg",
                "worldpaywpg.inquireOrder",
                "LIVE",
                "CUSTOM",
                null,
                "SUCCESS",
                "https://evil.example.com",
                new AuthInput("u", "p", "", ""),
                Map.of(),
                null,
                null,
                "{\"merchantCode\":\"M1\",\"orderCode\":\"O1\"}"
        );
        PlaygroundExecuteResult blocked =
                restTemplate.postForObject("/api/playground/execute", evilCustomCmd, PlaygroundExecuteResult.class);
        assertThat(blocked).isNotNull();
        assertThat(blocked.outcomeType()).isEqualTo("VALIDATION_ERROR");
        assertThat(blocked.resolvedEnvironment()).isEqualTo("CUSTOM");
        assertThat(blocked.sdkMaskedLogs()).isEmpty();
    }

    @Test
    void surfacesStructuredPgApiExceptionsAndFailFastValidationErrors() {
        // -1. PayPal 422 UNPROCESSABLE_ENTITY (details[0].issue = INSTRUMENT_DECLINED) -> PayPalApiException
        PlaygroundExecuteCommand ppErrorCmd = new PlaygroundExecuteCommand(
                "paypal",
                "paypal.captureOrder",
                "MOCK",
                "ERROR_4XX",
                null,
                new AuthInput("", "", "A21AA_MOCK_TOKEN", ""),
                Map.of("orderId", "5O190127TN364715T"),
                null,
                null,
                "{}"
        );
        PlaygroundExecuteResult ppErr =
                restTemplate.postForObject("/api/playground/execute", ppErrorCmd, PlaygroundExecuteResult.class);
        assertThat(ppErr).isNotNull();
        assertThat(ppErr.outcomeType()).isEqualTo("PG_API_ERROR");
        assertThat(ppErr.statusCode()).isEqualTo(422);
        assertThat(ppErr.javaReturnOrExceptionType()).isEqualTo("PayPalApiException");
        assertThat(ppErr.exceptionDetails())
                .containsEntry("errorCode", "INSTRUMENT_DECLINED")
                .containsEntry("errorName", "UNPROCESSABLE_ENTITY")
                .containsEntry("paypalDebugId", "pp-debug-err-422-20261228");

        // 0. Naver Pay HTTP 200 {"code":"Fail","error":{"type":"insufficient_funds"}} -> NaverPayApiException
        PlaygroundExecuteCommand npayErrorCmd = new PlaygroundExecuteCommand(
                "naverpay",
                "naverpay.applyPayment",
                "MOCK",
                "ERROR_4XX",
                null,
                new AuthInput("npay_cid", "npay_csec", "", ""),
                Map.of(),
                null,
                null,
                "{\"paymentId\":\"20261228NP_ERR\"}"
        );
        PlaygroundExecuteResult npayErr =
                restTemplate.postForObject("/api/playground/execute", npayErrorCmd, PlaygroundExecuteResult.class);
        assertThat(npayErr).isNotNull();
        assertThat(npayErr.outcomeType()).isEqualTo("PG_API_ERROR");
        assertThat(npayErr.javaReturnOrExceptionType()).isEqualTo("NaverPayApiException");
        assertThat(npayErr.exceptionDetails())
                .containsEntry("errorType", "insufficient_funds")
                .containsEntry("businessReplyError", true);

        // 1. Worldpay WPG HTTP 200 <reply><error code="5"> -> WorldpayWpgApiException
        PlaygroundExecuteCommand wpgErrorCmd = new PlaygroundExecuteCommand(
                "worldpaywpg",
                "worldpaywpg.inquireOrder",
                "MOCK",
                "ERROR_4XX",
                null,
                new AuthInput("wpg_user", "wpg_pass", "", ""),
                Map.of(),
                null,
                null,
                "{\"merchantCode\":\"MERCHANT_KR_01\",\"orderCode\":\"ORD-ERR\"}"
        );
        PlaygroundExecuteResult wpgErr =
                restTemplate.postForObject("/api/playground/execute", wpgErrorCmd, PlaygroundExecuteResult.class);
        assertThat(wpgErr).isNotNull();
        assertThat(wpgErr.outcomeType()).isEqualTo("PG_API_ERROR");
        assertThat(wpgErr.javaReturnOrExceptionType()).isEqualTo("WorldpayWpgApiException");

        // 2. Stripe 402 card_declined -> StripeApiException with declineCode & stripeRequestId
        PlaygroundExecuteCommand stripeErrorCmd = new PlaygroundExecuteCommand(
                "stripe",
                "stripe.getPaymentIntent",
                "MOCK",
                "ERROR_4XX",
                null,
                new AuthInput("", "", "sk_" + "test_mockKey", ""),
                Map.of("paymentIntentId", "pi_3QxMockDeclined"),
                null,
                null,
                null
        );
        PlaygroundExecuteResult stripeErr =
                restTemplate.postForObject("/api/playground/execute", stripeErrorCmd, PlaygroundExecuteResult.class);
        assertThat(stripeErr).isNotNull();
        assertThat(stripeErr.outcomeType()).isEqualTo("PG_API_ERROR");
        assertThat(stripeErr.statusCode()).isEqualTo(402);
        assertThat(stripeErr.javaReturnOrExceptionType()).isEqualTo("StripeApiException");
        assertThat(stripeErr.exceptionDetails())
                .containsEntry("declineCode", "insufficient_funds")
                .containsEntry("stripeRequestId", "req_mock_stripe_20261227");

        // 3. Fail-Fast SSRF block on untrusted HATEOAS origin
        PlaygroundExecuteCommand ssrfCmd = new PlaygroundExecuteCommand(
                "worldpayaccess",
                "worldpayaccess.queryPayment",
                "MOCK",
                "SUCCESS",
                null,
                new AuthInput("wp_u", "wp_p", "", ""),
                Map.of("selfHref", "https://attacker.example.com/api/payments/steal"),
                null,
                null,
                null
        );
        PlaygroundExecuteResult ssrfErr =
                restTemplate.postForObject("/api/playground/execute", ssrfCmd, PlaygroundExecuteResult.class);
        assertThat(ssrfErr).isNotNull();
        assertThat(ssrfErr.outcomeType()).isEqualTo("VALIDATION_ERROR");
        assertThat(ssrfErr.javaReturnOrExceptionType()).isEqualTo("IllegalArgumentException");
        assertThat(ssrfErr.sdkMaskedLogs()).isEmpty();
    }
}
