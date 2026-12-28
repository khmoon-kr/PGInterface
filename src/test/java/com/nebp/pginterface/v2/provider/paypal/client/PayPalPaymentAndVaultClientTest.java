package com.nebp.pginterface.v2.provider.paypal.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalAuth;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalRestClientConfig;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalTransportException;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalCustomerInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalExperienceContext;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalMoneyInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalWalletSourceInfo;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalAuthorizationCaptureRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalPaymentTokenCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalReauthorizeRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalRefundRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalSetupTokenCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalAuthorizationResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalCaptureResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalCustomerPaymentTokensResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalPaymentTokenResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalRefundResponse;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalSetupTokenResponse;
import java.net.SocketTimeoutException;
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
 * {@link PayPalPaymentClient}(Payments v2 7종 API)와 {@link PayPalVaultClient}(Vault v3 6종 API)의
 * 요청·응답 매핑, Vault 결제 토큰 경로({@code /v3/vault/payment-tokens/[MASKED]}) 마스킹 및
 * 타임아웃 전송 장애 시 원인 예외 트리 정화를 검증하는 슬라이스 테스트입니다.
 */
@RestClientTest({PayPalPaymentClient.class, PayPalVaultClient.class})
@Import(PayPalRestClientConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class PayPalPaymentAndVaultClientTest {

    private static final HttpAuth BEARER = PayPalAuth.bearer("A21AA_VAULT_BEARER_SECRET");

    @Autowired
    private PayPalPaymentClient paymentClient;

    @Autowired
    private PayPalVaultClient vaultClient;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void executesPaymentsV2AndVaultV3LifecycleAndMasksVaultPaymentTokenPathAndToString(CapturedOutput output) {
        String rawPaymentTokenId = "vault_pm_tok_secret_9988";

        // Payments v2: getAuthorization -> captureAuthorization -> reauthorizeAuthorization -> voidAuthorization -> getCapture -> refundCapture -> getRefund
        server.expect(requestTo("https://api-m.paypal.com/v2/payments/authorizations/AUTH_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":"AUTH_01","status":"CREATED","amount":{"currency_code":"USD","value":"50.00"}}
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://api-m.paypal.com/v2/payments/authorizations/AUTH_01/capture"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("PayPal-Request-Id", "idem-auth-cap-01"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"id":"CAP_01","status":"COMPLETED","final_capture":true,"amount":{"currency_code":"USD","value":"50.00"}}
                        """));

        server.expect(requestTo("https://api-m.paypal.com/v2/payments/authorizations/AUTH_02/reauthorize"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"id":"AUTH_02_RE","status":"CREATED","amount":{"currency_code":"USD","value":"20.00"}}
                        """));

        server.expect(requestTo("https://api-m.paypal.com/v2/payments/authorizations/AUTH_02/void"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        server.expect(requestTo("https://api-m.paypal.com/v2/payments/captures/CAP_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":"CAP_01","status":"COMPLETED"}
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://api-m.paypal.com/v2/payments/captures/CAP_01/refund"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("PayPal-Request-Id", "idem-ref-01"))
                .andExpect(jsonPath("$.amount.value").value("15.00"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"id":"REF_01","status":"COMPLETED","amount":{"currency_code":"USD","value":"15.00"}}
                        """));

        server.expect(requestTo("https://api-m.paypal.com/v2/payments/refunds/REF_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":"REF_01","status":"COMPLETED"}
                        """, MediaType.APPLICATION_JSON));

        // Vault v3 on SANDBOX
        server.expect(requestTo("https://api-m.sandbox.paypal.com/v3/vault/setup-tokens"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"id":"SETUP_TOK_01","status":"PAYER_ACTION_REQUIRED","customer":{"id":"PP_CUST_01"}}
                        """));

        server.expect(requestTo("https://api-m.sandbox.paypal.com/v3/vault/setup-tokens/SETUP_TOK_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":"SETUP_TOK_01","status":"APPROVED"}
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://api-m.sandbox.paypal.com/v3/vault/payment-tokens"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("""
                        {
                          "id": "%s",
                          "customer": {"id": "PP_CUST_01", "merchant_customer_id": "M-101"},
                          "payment_source": {
                            "paypal": {"email_address": "vault_payer@example.com", "account_id": "ACC_01"}
                          }
                        }
                        """.formatted(rawPaymentTokenId)));

        server.expect(requestTo("https://api-m.sandbox.paypal.com/v3/vault/payment-tokens/" + rawPaymentTokenId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":"%s","customer":{"id":"PP_CUST_01"}}
                        """.formatted(rawPaymentTokenId), MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://api-m.sandbox.paypal.com/v3/vault/payment-tokens?customer_id=PP_CUST_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "total_items": 1,
                          "customer": {"id": "PP_CUST_01"},
                          "payment_tokens": [{"id": "%s"}]
                        }
                        """.formatted(rawPaymentTokenId), MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://api-m.sandbox.paypal.com/v3/vault/payment-tokens/" + rawPaymentTokenId))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        PayPalAuthorizationResponse authRes = paymentClient.getAuthorization(BEARER, "AUTH_01");
        assertThat(authRes.amount().value()).isEqualTo("50.00");

        PayPalCaptureResponse capRes = paymentClient.captureAuthorization(
                BEARER, "AUTH_01", PayPalAuthorizationCaptureRequest.fullCapture(), "idem-auth-cap-01");
        assertThat(capRes.id()).isEqualTo("CAP_01");

        assertThat(paymentClient.reauthorizeAuthorization(
                BEARER, "AUTH_02", new PayPalReauthorizeRequest(PayPalMoneyInfo.of("USD", "20.00")), "idem-reauth")
                .id()).isEqualTo("AUTH_02_RE");
        paymentClient.voidAuthorization(BEARER, "AUTH_02", "idem-void");
        assertThat(paymentClient.getCapture(BEARER, "CAP_01").status()).isEqualTo("COMPLETED");

        PayPalRefundResponse refRes = paymentClient.refundCapture(
                BEARER, "CAP_01", PayPalRefundRequest.partial("USD", "15.00", "Partial refund"), "idem-ref-01");
        assertThat(refRes.id()).isEqualTo("REF_01");
        assertThat(paymentClient.getRefund(BEARER, "REF_01").status()).isEqualTo("COMPLETED");

        PayPalVaultClient sandboxVault = vaultClient.forEnvironment(EndpointEnvironment.SANDBOX);
        PayPalSetupTokenResponse setupRes = sandboxVault.createSetupToken(
                BEARER,
                new PayPalSetupTokenCreateRequest(
                        new PayPalCustomerInfo(null, null, "M-101"),
                        PayPalPaymentSource.ofPayPal(new PayPalWalletSourceInfo(
                                null, null, null, null, null,
                                new PayPalExperienceContext("EBP Store", "en-US", null, null, null,
                                        "https://pay.example.com/return", "https://pay.example.com/cancel",
                                        "ON_PAYER_APPROVAL"),
                                null, "Monthly Subscription", "MERCHANT", "IMMEDIATE", "CONSUMER", false
                        ))
                ),
                "idem-setup-01"
        );
        assertThat(setupRes.id()).isEqualTo("SETUP_TOK_01");
        assertThat(sandboxVault.getSetupToken(BEARER, "SETUP_TOK_01").status()).isEqualTo("APPROVED");

        PayPalPaymentTokenResponse pmToken = sandboxVault.createPaymentToken(
                BEARER,
                PayPalPaymentTokenCreateRequest.fromSetupToken("SETUP_TOK_01", null),
                "idem-pm-tok-01"
        );
        assertThat(pmToken.id()).isEqualTo(rawPaymentTokenId);
        assertThat(pmToken.toString()).contains("id=[MASKED]").doesNotContain(rawPaymentTokenId);

        assertThat(sandboxVault.getPaymentToken(BEARER, rawPaymentTokenId).id()).isEqualTo(rawPaymentTokenId);
        PayPalCustomerPaymentTokensResponse listRes = sandboxVault.listCustomerPaymentTokens(BEARER, "PP_CUST_01");
        assertThat(listRes.paymentTokens()).hasSize(1);
        assertThat(listRes.paymentTokens().get(0).toString()).doesNotContain(rawPaymentTokenId);
        sandboxVault.deletePaymentToken(BEARER, rawPaymentTokenId);

        assertThat(output.getAll())
                .contains("/v3/vault/payment-tokens/[MASKED]")
                .doesNotContain("/v3/vault/payment-tokens/" + rawPaymentTokenId)
                .doesNotContain("vault_payer@example.com")
                .doesNotContain("A21AA_VAULT_BEARER_SECRET");

        server.verify();
    }

    @Test
    void masksVaultPaymentTokenPathAndStripsCauseOnTransportTimeout() {
        String secretTokenId = "vault_pm_timeout_secret_777";
        server.expect(requestTo("https://api-m.paypal.com/v3/vault/payment-tokens/" + secretTokenId))
                .andExpect(method(HttpMethod.GET))
                .andRespond(req -> {
                    throw new SocketTimeoutException(
                            "Read timed out calling https://api-m.paypal.com/v3/vault/payment-tokens/" + secretTokenId);
                });

        assertThatThrownBy(() -> vaultClient.getPaymentToken(BEARER, secretTokenId))
                .isInstanceOf(PayPalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("/v3/vault/payment-tokens/[MASKED]")
                            .doesNotContain(secretTokenId);
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }
}
