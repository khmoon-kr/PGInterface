package com.nebp.pginterface.v2.provider.paypal.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalAuth;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalRestClientConfig;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalApiException;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalErrorCode;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalOrderAmountInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPatchOperation;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPurchaseUnit;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOAuthTokenRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderActionRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderUpdateRequest;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalOAuthTokenResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalOrderResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * {@link PayPalAuthClient}(서버 OAuth2 토큰 및 Web SDK v6 {@code client_token})와
 * {@link PayPalOrderClient}(Orders v2 5종 API)의 프로토콜 직렬화, Live/Sandbox URL 전환,
 * 422 {@code INSTRUMENT_DECLINED} 이슈 파싱 및 Zero-Leak 마스킹을 검증하는 슬라이스 테스트입니다.
 */
@RestClientTest({PayPalAuthClient.class, PayPalOrderClient.class})
@Import(PayPalRestClientConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class PayPalAuthAndOrderClientTest {

    private static final String CLIENT_SECRET = "EPayPal_MockSecret_998877";
    private static final String SERVER_ACCESS_TOKEN = "A21AA_SERVER_BEARER_SECRET_01";
    private static final String SDK_V6_CLIENT_TOKEN = "A21AA_WEB_SDK_V6_CLIENT_TOKEN_01";

    @Autowired
    private PayPalAuthClient authClient;

    @Autowired
    private PayPalOrderClient orderClient;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void issuesSdkV6ClientTokenAndExecutesOrdersV2LifecycleAcrossSandboxAndLive(CapturedOutput output) {
        BasicAuth basic = PayPalAuth.clientCredentials("AePayPalClientId01", CLIENT_SECRET);
        HttpAuth bearer = PayPalAuth.bearerWithContext(
                SERVER_ACCESS_TOKEN, "EBP_BN_CODE", "eyJhbGciOiJub25lIn0.secretAssertion", "cmid-sdk-v6-01");

        // 1. Web SDK v6 browser-safe client_token on SANDBOX
        server.expect(requestTo("https://api-m.sandbox.paypal.com/v1/oauth2/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", containsString("application/x-www-form-urlencoded")))
                .andExpect(content().string(containsString("grant_type=client_credentials")))
                .andExpect(content().string(containsString("response_type=client_token")))
                .andExpect(content().string(containsString("intent=sdk_init")))
                .andExpect(content().string(containsString("domains%5B%5D=pay.example.com%2Cshop.example.com")))
                .andRespond(withSuccess("""
                        {
                          "scope": "https://uri.paypal.com/services/payments/orders/client_sdk_orders_api",
                          "access_token": "%s",
                          "token_type": "Bearer",
                          "app_id": "APP-80W284485P519543T",
                          "expires_in": 900,
                          "nonce": "2026-12-28T10:00:00Z_secret_nonce"
                        }
                        """.formatted(SDK_V6_CLIENT_TOKEN), MediaType.APPLICATION_JSON));

        // 2. createOrder on SANDBOX
        server.expect(requestTo("https://api-m.sandbox.paypal.com/v2/checkout/orders"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Prefer", "return=representation"))
                .andExpect(header("PayPal-Request-Id", "idem-pp-order-01"))
                .andExpect(header("PayPal-Partner-Attribution-Id", "EBP_BN_CODE"))
                .andExpect(header("PayPal-Client-Metadata-Id", "cmid-sdk-v6-01"))
                .andExpect(jsonPath("$.intent").value("CAPTURE"))
                .andExpect(jsonPath("$.purchase_units[0].amount.value").value("25.00"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "id": "5O190127TN364715T",
                                  "intent": "CAPTURE",
                                  "status": "CREATED",
                                  "links": [
                                    {"href": "https://api-m.sandbox.paypal.com/v2/checkout/orders/5O190127TN364715T", "rel": "self", "method": "GET"}
                                  ],
                                  "unknown_future_field": true
                                }
                                """));

        // 3. updateOrder (PATCH RFC 6902 top-level JSON array -> 204 No Content)
        server.expect(requestTo("https://api-m.sandbox.paypal.com/v2/checkout/orders/5O190127TN364715T"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(jsonPath("$[0].op").value("replace"))
                .andExpect(jsonPath("$[0].path").value("/purchase_units/@reference_id=='default'/amount"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        // 4. captureOrder on LIVE
        server.expect(requestTo("https://api-m.paypal.com/v2/checkout/orders/5O190127TN364715T/capture"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("PayPal-Request-Id", "idem-pp-cap-01"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "id": "5O190127TN364715T",
                                  "status": "COMPLETED",
                                  "payer": {
                                    "payer_id": "PAYER123",
                                    "email_address": "buyer_secret@example.com"
                                  },
                                  "purchase_units": [
                                    {
                                      "reference_id": "default",
                                      "payments": {
                                        "captures": [
                                          {
                                            "id": "2GG279541U471931P",
                                            "status": "COMPLETED",
                                            "amount": {"currency_code": "USD", "value": "30.00"},
                                            "seller_receivable_breakdown": {
                                              "gross_amount": {"currency_code": "USD", "value": "30.00"},
                                              "paypal_fee": {"currency_code": "USD", "value": "1.37"},
                                              "net_amount": {"currency_code": "USD", "value": "28.63"}
                                            }
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                                """));

        // 5. getOrder & authorizeOrder
        server.expect(requestTo("https://api-m.paypal.com/v2/checkout/orders/5O190127TN364715T"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":"5O190127TN364715T","status":"COMPLETED"}
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://api-m.paypal.com/v2/checkout/orders/9AUTH01/authorize"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"id":"9AUTH01","status":"COMPLETED"}
                        """, MediaType.APPLICATION_JSON));

        PayPalOAuthTokenResponse sdkToken = authClient
                .forEnvironment(EndpointEnvironment.SANDBOX)
                .issueToken(basic, PayPalOAuthTokenRequest.sdkClientToken(
                        List.of("pay.example.com", "shop.example.com"), "cust_01"));
        assertThat(sdkToken.accessToken()).isEqualTo(SDK_V6_CLIENT_TOKEN);
        assertThat(sdkToken.toString()).contains("accessToken=[MASKED]").doesNotContain(SDK_V6_CLIENT_TOKEN);

        PayPalOrderClient sandboxOrders = orderClient.forEnvironment(EndpointEnvironment.SANDBOX);
        PayPalOrderResponse created = sandboxOrders.createOrder(
                bearer,
                PayPalOrderCreateRequest.ofCapture(
                        List.of(PayPalPurchaseUnit.of("default", "INV-PP-01", "USD", "25.00")),
                        null
                ),
                "idem-pp-order-01"
        );
        assertThat(created.id()).isEqualTo("5O190127TN364715T");

        sandboxOrders.updateOrder(
                bearer,
                "5O190127TN364715T",
                PayPalOrderUpdateRequest.of(PayPalPatchOperation.replace(
                        "/purchase_units/@reference_id=='default'/amount",
                        PayPalOrderAmountInfo.of("USD", "30.00")
                ))
        );

        PayPalOrderResponse captured = orderClient
                .forEnvironment(EndpointEnvironment.LIVE)
                .captureOrder(bearer, "5O190127TN364715T", PayPalOrderActionRequest.empty(), "idem-pp-cap-01");
        assertThat(captured.status()).isEqualTo("COMPLETED");
        assertThat(captured.purchaseUnits().get(0).payments().captures().get(0).id()).isEqualTo("2GG279541U471931P");
        assertThat(captured.payer().toString()).doesNotContain("buyer_secret@example.com");

        assertThat(orderClient.getOrder(bearer, "5O190127TN364715T").status()).isEqualTo("COMPLETED");
        assertThat(orderClient.authorizeOrder(bearer, "9AUTH01", null, "idem-auth-01").id()).isEqualTo("9AUTH01");

        assertThat(output.getAll())
                .doesNotContain(CLIENT_SECRET)
                .doesNotContain(SERVER_ACCESS_TOKEN)
                .doesNotContain(SDK_V6_CLIENT_TOKEN)
                .doesNotContain("eyJhbGciOiJub25lIn0.secretAssertion")
                .doesNotContain("buyer_secret@example.com");

        server.verify();
    }

    @Test
    void maps422InstrumentDeclinedWithDebugIdAndRejectsPathTraversalAndUntrustedBaseUrl() {
        HttpAuth bearer = PayPalAuth.bearer(SERVER_ACCESS_TOKEN);

        server.expect(requestTo("https://api-m.paypal.com/v2/checkout/orders/5O190127TN364715T/capture"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "name": "UNPROCESSABLE_ENTITY",
                                  "message": "The requested action could not be performed, semantically incorrect, or failed business validation.",
                                  "debug_id": "f86157c6a9210",
                                  "details": [
                                    {
                                      "issue": "INSTRUMENT_DECLINED",
                                      "description": "The instrument presented was either declined by the processor or bank."
                                    }
                                  ]
                                }
                                """));

        assertThatThrownBy(() -> orderClient.captureOrder(bearer, "5O190127TN364715T", null, null))
                .isInstanceOf(PayPalApiException.class)
                .satisfies(ex -> {
                    PayPalApiException ppEx = (PayPalApiException) ex;
                    assertThat(ppEx.is4xxClientError()).isTrue();
                    assertThat(ppEx.getErrorCode()).isEqualTo("INSTRUMENT_DECLINED");
                    assertThat(ppEx.getErrorName()).isEqualTo("UNPROCESSABLE_ENTITY");
                    assertThat(ppEx.getDebugId()).isEqualTo("f86157c6a9210");
                    assertThat(ppEx.matches(PayPalErrorCode.INSTRUMENT_DECLINED)).isTrue();
                    assertThat(ppEx.matches(PayPalErrorCode.UNPROCESSABLE_ENTITY)).isTrue();
                });

        assertThatThrownBy(() -> orderClient.getOrder(bearer, "../orders"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> orderClient.withBaseUrl("https://attacker.example.com"))
                .isInstanceOf(IllegalArgumentException.class);

        server.verify();
    }
}
