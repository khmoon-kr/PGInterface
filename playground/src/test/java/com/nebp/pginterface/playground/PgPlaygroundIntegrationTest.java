package com.nebp.pginterface.playground;

import static org.assertj.core.api.Assertions.assertThat;

import com.nebp.pginterface.playground.catalog.CatalogModels.ApiEndpointSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PathParamSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PayloadPresetSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import com.nebp.pginterface.playground.execution.PlaygroundModels.AuthInput;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteCommand;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 * 실제 {@code com.nebp.pginterface.v2} SDK End-to-End 실행·마스킹·예외 분기를 전수 검증하는 통합 테스트입니다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PgPlaygroundIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void servesIndexHtmlAndExecutesAll62ApisAndAllPresetsEndToEnd() {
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
        assertThat(catalog).hasSize(6);

        int totalApis = 0;
        for (PgProviderSpec pg : catalog) {
            AuthInput auth = new AuthInput(
                    pg.defaultMockUsername(),
                    pg.defaultMockPassword(),
                    pg.defaultMockBearerToken(),
                    "stripe".equals(pg.id()) ? "acct_1ConnectTest" : ""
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

                    // Verify protocol-specific wire encoding & Zero-Leak toString()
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
                }
            }
        }
        assertThat(totalApis).isEqualTo(62);
    }

    @Test
    void surfacesStructuredPgApiExceptionsAndFailFastValidationErrors() {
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
