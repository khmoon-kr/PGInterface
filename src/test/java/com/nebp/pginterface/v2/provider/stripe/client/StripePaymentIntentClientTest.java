package com.nebp.pginterface.v2.provider.stripe.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.core.http.HeaderAuth;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.provider.stripe.config.StripeRestClientConfig;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeApiException;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeErrorCode;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeTransportException;
import com.nebp.pginterface.v2.provider.stripe.model.StripeCardPaymentMethodOption;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCancelRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCaptureRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentConfirmRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeRefundCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.response.StripePaymentIntentResponse;
import com.nebp.pginterface.v2.provider.stripe.response.StripeRefundResponse;
import java.net.SocketTimeoutException;
import java.util.Map;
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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * {@link StripePaymentIntentClient}와 {@link StripeRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(StripePaymentIntentClient.class)
@Import(StripeRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.stripe.base-url=https://api.stripe.com"
})
@ExtendWith(OutputCaptureExtension.class)
class StripePaymentIntentClientTest {

    private static final String RAW_SECRET_KEY = "sk_" + "test_mockStoreUsKey01";
    private static final BearerAuth STORE_AUTH = BearerAuth.of(RAW_SECRET_KEY);

    @Autowired
    private StripePaymentIntentClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * PaymentIntent 생성 요청 시 중첩 브래킷 {@code application/x-www-form-urlencoded} 파라미터와
     * {@code Stripe-Version: 2026-12-16.endive}, {@code Idempotency-Key} 헤더가 전송되고,
     * 응답 {@code client_secret}이 HTTP 로그 및 {@code toString()}에서 마스킹되는지 검증합니다.
     */
    @Test
    void createPaymentIntentEncodesNestedBracketFormSendsStripeVersionAndMasksClientSecret(
            CapturedOutput output
    ) {
        String rawClientSecret = "pi_3Qx9988_secret_liveSecretToken777";
        String responseJson = """
                {
                  "id": "pi_3Qx9988",
                  "object": "payment_intent",
                  "amount": 2500,
                  "amount_capturable": 0,
                  "amount_received": 0,
                  "currency": "usd",
                  "status": "requires_payment_method",
                  "capture_method": "automatic_async",
                  "confirmation_method": "automatic",
                  "client_secret": "%s",
                  "customer": "cus_test_01",
                  "setup_future_usage": "off_session",
                  "payment_method_types": ["card"],
                  "metadata": {
                    "order_id": "ORD-20261227-01",
                    "store_id": "STORE-US-01"
                  },
                  "futureUnknownField": "ignored"
                }
                """.formatted(rawClientSecret);

        MultiValueMap<String, String> expectedForm = new LinkedMultiValueMap<>();
        expectedForm.add("amount", "2500");
        expectedForm.add("currency", "usd");
        expectedForm.add("customer", "cus_test_01");
        expectedForm.add("setup_future_usage", "off_session");
        expectedForm.add("automatic_payment_methods[enabled]", "true");
        expectedForm.add("metadata[order_id]", "ORD-20261227-01");
        expectedForm.add("metadata[store_id]", "STORE-US-01");

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + RAW_SECRET_KEY))
                .andExpect(header("Stripe-Version", "2026-12-16.endive"))
                .andExpect(header("Idempotency-Key", "idem-pi-create-01"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().formData(expectedForm))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        StripePaymentIntentCreateRequest request = StripePaymentIntentCreateRequest.ofAutomatic(
                2500L,
                "usd",
                "cus_test_01",
                "off_session",
                Map.of("order_id", "ORD-20261227-01", "store_id", "STORE-US-01")
        );

        StripePaymentIntentResponse response =
                client.createPaymentIntent(STORE_AUTH, request, "idem-pi-create-01");
        server.verify();

        assertThat(response.id()).isEqualTo("pi_3Qx9988");
        assertThat(response.status()).isEqualTo("requires_payment_method");
        assertThat(response.clientSecret()).isEqualTo(rawClientSecret);
        assertThat(response.metadata()).containsEntry("order_id", "ORD-20261227-01");
        assertThat(response.toString())
                .contains("clientSecret=[MASKED]")
                .doesNotContain(rawClientSecret);

        assertThat(output.getAll())
                .doesNotContain(RAW_SECRET_KEY)
                .doesNotContain(rawClientSecret);
    }

    /**
     * Connect 하위 가맹점 위임({@code Stripe-Account}), 3DS {@code confirm}, 오프세션 MIT 과금,
     * 부분 수동 매입({@code capture}), 취소({@code cancel}), 단건 조회 및 환불 생성·조회가
     * 공식 엔드포인트와 1:1로 매핑되는지 검증합니다.
     */
    @Test
    void supportsConfirmWithConnectDelegationOffSessionMitCaptureCancelRetrieveAndRefundLifecycle() {
        HttpAuth connectAuth = STORE_AUTH.andThen(HeaderAuth.of("Stripe-Account", "acct_1ConnectSubStore"));

        String requiresActionJson = """
                {
                  "id": "pi_3ds_01",
                  "object": "payment_intent",
                  "amount": 5000,
                  "currency": "usd",
                  "status": "requires_action",
                  "next_action": {
                    "type": "redirect_to_url",
                    "redirect_to_url": {
                      "return_url": "https://pay.example.com/stripe/return",
                      "url": "https://hooks.stripe.com/redirect/authenticate/src_123"
                    }
                  }
                }
                """;

        String succeededIntentJson = """
                {
                  "id": "pi_mit_02",
                  "object": "payment_intent",
                  "amount": 4000,
                  "amount_capturable": 1000,
                  "amount_received": 3000,
                  "currency": "usd",
                  "status": "succeeded",
                  "customer": "cus_test_01",
                  "payment_method": "pm_card_visa_01",
                  "latest_charge": "ch_3QxMit02"
                }
                """;

        String canceledIntentJson = """
                {
                  "id": "pi_cancel_03",
                  "object": "payment_intent",
                  "amount": 2000,
                  "currency": "usd",
                  "status": "canceled",
                  "cancellation_reason": "requested_by_customer"
                }
                """;

        String refundJson = """
                {
                  "id": "re_3QxRefund01",
                  "object": "refund",
                  "amount": 1500,
                  "currency": "usd",
                  "payment_intent": "pi_mit_02",
                  "charge": "ch_3QxMit02",
                  "status": "succeeded",
                  "reason": "requested_by_customer"
                }
                """;

        MultiValueMap<String, String> expectedConfirmForm = new LinkedMultiValueMap<>();
        expectedConfirmForm.add("payment_method", "pm_card_3ds_01");
        expectedConfirmForm.add("return_url", "https://pay.example.com/stripe/return");
        expectedConfirmForm.add("payment_method_options[card][request_three_d_secure]", "any");

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents/pi_3ds_01/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + RAW_SECRET_KEY))
                .andExpect(header("Stripe-Account", "acct_1ConnectSubStore"))
                .andExpect(header("Stripe-Version", "2026-12-16.endive"))
                .andExpect(content().formData(expectedConfirmForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(requiresActionJson));

        MultiValueMap<String, String> expectedMitForm = new LinkedMultiValueMap<>();
        expectedMitForm.add("amount", "4000");
        expectedMitForm.add("currency", "usd");
        expectedMitForm.add("customer", "cus_test_01");
        expectedMitForm.add("payment_method", "pm_card_visa_01");
        expectedMitForm.add("confirm", "true");
        expectedMitForm.add("off_session", "true");
        expectedMitForm.add("metadata[billing_cycle]", "2026-12");

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().formData(expectedMitForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(succeededIntentJson));

        MultiValueMap<String, String> expectedCaptureForm = new LinkedMultiValueMap<>();
        expectedCaptureForm.add("amount_to_capture", "3000");
        expectedCaptureForm.add("final_capture", "false");

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents/pi_mit_02/capture"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "idem-cap-01"))
                .andExpect(content().formData(expectedCaptureForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(succeededIntentJson));

        MultiValueMap<String, String> expectedCancelForm = new LinkedMultiValueMap<>();
        expectedCancelForm.add("cancellation_reason", "requested_by_customer");

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents/pi_cancel_03/cancel"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().formData(expectedCancelForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(canceledIntentJson));

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents/pi_mit_02"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(succeededIntentJson));

        MultiValueMap<String, String> expectedRefundForm = new LinkedMultiValueMap<>();
        expectedRefundForm.add("payment_intent", "pi_mit_02");
        expectedRefundForm.add("amount", "1500");
        expectedRefundForm.add("reason", "requested_by_customer");
        expectedRefundForm.add("metadata[refund_order_id]", "RF-01");

        server.expect(requestTo("https://api.stripe.com/v1/refunds"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "idem-rf-01"))
                .andExpect(content().formData(expectedRefundForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(refundJson));

        server.expect(requestTo("https://api.stripe.com/v1/refunds/re_3QxRefund01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(refundJson));

        StripePaymentIntentResponse confirmed = client.confirmPaymentIntent(
                connectAuth,
                "pi_3ds_01",
                new StripePaymentIntentConfirmRequest(
                        "pm_card_3ds_01",
                        "https://pay.example.com/stripe/return",
                        null,
                        null,
                        null,
                        null,
                        StripeCardPaymentMethodOption.ofThreeDSecure("any")
                ),
                "idem-confirm-01"
        );
        StripePaymentIntentResponse mitCharged = client.createPaymentIntent(
                STORE_AUTH,
                StripePaymentIntentCreateRequest.ofOffSessionMit(
                        4000L, "usd", "cus_test_01", "pm_card_visa_01", Map.of("billing_cycle", "2026-12")),
                "idem-mit-01"
        );
        StripePaymentIntentResponse captured = client.capturePaymentIntent(
                STORE_AUTH,
                "pi_mit_02",
                StripePaymentIntentCaptureRequest.partial(3000L, Boolean.FALSE),
                "idem-cap-01"
        );
        StripePaymentIntentResponse canceled = client.cancelPaymentIntent(
                STORE_AUTH,
                "pi_cancel_03",
                StripePaymentIntentCancelRequest.ofReason("requested_by_customer"),
                null
        );
        StripePaymentIntentResponse retrieved = client.getPaymentIntent(STORE_AUTH, "pi_mit_02");
        StripeRefundResponse refunded = client.createRefund(
                STORE_AUTH,
                StripeRefundCreateRequest.partialForPaymentIntent(
                        "pi_mit_02", 1500L, "requested_by_customer", Map.of("refund_order_id", "RF-01")),
                "idem-rf-01"
        );
        StripeRefundResponse retrievedRefund = client.getRefund(STORE_AUTH, refunded.id());
        server.verify();

        assertThat(confirmed.status()).isEqualTo("requires_action");
        assertThat(confirmed.nextAction().redirectToUrl().url())
                .isEqualTo("https://hooks.stripe.com/redirect/authenticate/src_123");
        assertThat(mitCharged.status()).isEqualTo("succeeded");
        assertThat(captured.amountReceived()).isEqualTo(3000L);
        assertThat(canceled.cancellationReason()).isEqualTo("requested_by_customer");
        assertThat(retrieved.latestCharge()).isEqualTo("ch_3QxMit02");
        assertThat(retrievedRefund.amount()).isEqualTo(1500L);
    }

    /**
     * HTTP {@code 402} 카드 거절 응답 본문에 {@code error.payment_intent.client_secret} 및 에코된
     * 시크릿이 포함되더라도 {@link StripeApiException}에서 {@code code}, {@code decline_code},
     * {@code Request-Id}, 실패 인텐트 ID는 보존되고 {@code client_secret}은 어디에도 남지 않는지 검증합니다.
     */
    @Test
    void mapsCardDeclineErrorWithDeclineCodeRequestIdAndNeverLeaksEmbeddedClientSecret(
            CapturedOutput output
    ) {
        String leakedClientSecret = "pi_3QxDeclined_secret_shouldNeverAppear999";
        String errorJson = """
                {
                  "error": {
                    "type": "card_error",
                    "code": "card_declined",
                    "decline_code": "insufficient_funds",
                    "message": "Your card has insufficient funds for %s",
                    "param": "payment_method",
                    "doc_url": "https://docs.stripe.com/error-codes/card-declined",
                    "payment_intent": {
                      "id": "pi_3QxDeclined",
                      "object": "payment_intent",
                      "status": "requires_payment_method",
                      "client_secret": "%s"
                    }
                  }
                }
                """.formatted(leakedClientSecret, leakedClientSecret);

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED)
                        .header("Request-Id", "req_stripe_402_01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(errorJson));

        assertThatThrownBy(() -> client.createPaymentIntent(
                STORE_AUTH,
                StripePaymentIntentCreateRequest.ofOffSessionMit(
                        9900L, "usd", "cus_01", "pm_01", null),
                "idem-decline-01"))
                .isInstanceOf(StripeApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    StripeApiException apiEx = (StripeApiException) ex;
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.getRequestId()).isEqualTo("req_stripe_402_01");
                    assertThat(apiEx.getErrorType()).isEqualTo("card_error");
                    assertThat(apiEx.getDeclineCode()).isEqualTo("insufficient_funds");
                    assertThat(apiEx.getParam()).isEqualTo("payment_method");
                    assertThat(apiEx.getDocUrl()).isEqualTo("https://docs.stripe.com/error-codes/card-declined");
                    assertThat(apiEx.matches(StripeErrorCode.CARD_DECLINED)).isTrue();
                    assertThat(apiEx.matches(StripeErrorCode.INSUFFICIENT_FUNDS)).isTrue();
                    assertThat(apiEx.resolveKnownErrorCode()).isEqualTo(StripeErrorCode.CARD_DECLINED);
                    assertThat(apiEx.getErrorDetail().paymentIntent().id()).isEqualTo("pi_3QxDeclined");
                    assertThat(apiEx.getErrorMessage())
                            .contains("pi_[MASKED]")
                            .doesNotContain(leakedClientSecret);
                    assertThat(apiEx.getErrorDetail().toString()).doesNotContain(leakedClientSecret);
                });

        server.verify();
        assertThat(output.getAll()).doesNotContain(leakedClientSecret);
    }

    /**
     * 경로 탐색 문자를 즉시 차단하고 타임아웃 발생 시 예외 메시지의 {@code sk_...} 및
     * {@code pi_..._secret_...}를 마스킹하며 오염된 원인 예외를 제거하는지 검증합니다.
     */
    @Test
    void rejectsPathTraversalAndSanitizesSecretInTransportFailure() {
        assertThatThrownBy(() -> client.getPaymentIntent(STORE_AUTH, "../customers"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("paymentIntentId");

        assertThatThrownBy(() -> client.getRefund(STORE_AUTH, "re_1/.."))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("refundId");

        server.expect(requestTo("https://api.stripe.com/v1/payment_intents"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException(
                            "Read timed out with " + "sk_" + "live_mockLeak111 and pi_3Qx_secret_clientLeak222");
                });

        assertThatThrownBy(() -> client.createPaymentIntent(
                STORE_AUTH,
                StripePaymentIntentCreateRequest.ofAutomatic(1000L, "usd", null, null, null),
                null))
                .isInstanceOf(StripeTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("sk_[MASKED]")
                            .contains("pi_[MASKED]")
                            .doesNotContain("live_mockLeak111")
                            .doesNotContain("pi_3Qx_secret_clientLeak222");
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }
}
