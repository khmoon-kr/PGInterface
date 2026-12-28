package com.nebp.pginterface.v2.provider.checkoutcom.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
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
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComErrorCode;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComTransportException;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComCustomerInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComPaymentSource;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComCaptureRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComPaymentRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComRefundRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComVoidRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComActionAcceptedResponse;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComPaymentActionsResponse;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComPaymentResponse;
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

/**
 * {@link CheckoutComPaymentClient}와 {@link CheckoutComRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(CheckoutComPaymentClient.class)
@Import(CheckoutComRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.checkoutcom.base-url=https://api.checkout.com"
})
@ExtendWith(OutputCaptureExtension.class)
class CheckoutComPaymentClientTest {

    private static final BearerAuth STORE_EU_AUTH = BearerAuth.of("sk_live_store_eu_secret_7788");

    @Autowired
    private CheckoutComPaymentClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 네트워크 토큰 + 폴백 카드 및 저장된 Instrument ID 기반 MIT 정기결제({@code POST /payments}) 호출 시
     * {@code BearerAuth}, {@code Cko-Idempotency-Key} 및 테넌트 서브도메인이 적용되고,
     * 카드번호·토큰·CVV·크립토그램이 로그와 {@code toString()}에서 마스킹되는지 검증합니다.
     */
    @Test
    void requestPaymentSupportsNetworkTokenFallbackAndStoredInstrumentMitWithoutLeakingSecrets(CapturedOutput output) {
        String rawDpan = "4500622868341387";
        String rawCryptogram = "hv8mUFzPzRZoCAAAAAEQBDMAAAA=";
        String rawFallbackPan = "4500622868300003";
        String rawFallbackCvv = "741";

        String responseJson = """
                {
                  "id": "pay_sfy7igabmxgizmodfstqzv4jei",
                  "action_id": "act_sfy7igabmxgizmodfstqzv4jei",
                  "amount": 6500,
                  "currency": "EUR",
                  "approved": true,
                  "status": "Authorized",
                  "auth_code": "770687",
                  "response_code": "10000",
                  "response_summary": "Approved",
                  "3ds": {
                    "downgraded": false,
                    "enrolled": "Y",
                    "cryptogram": "secret_3ds_response_cryptogram"
                  },
                  "risk": { "flagged": false },
                  "source": {
                    "type": "card",
                    "id": "src_v3rde7z5rvie5j3nj6byb37n54",
                    "expiry_month": 12,
                    "expiry_year": 2029,
                    "scheme": "Visa",
                    "last4": "0003",
                    "bin": "450062"
                  },
                  "processing": {
                    "retrieval_reference_number": "909913440644",
                    "pan_type_processed": "dpan",
                    "fallback_source_used": false
                  },
                  "scheme_id": "489341065491658",
                  "_links": {
                    "self": {
                      "href": "https://evp-eu.api.checkout.com/payments/pay_sfy7igabmxgizmodfstqzv4jei"
                    },
                    "capture": {
                      "href": "https://evp-eu.api.checkout.com/payments/pay_sfy7igabmxgizmodfstqzv4jei/captures"
                    }
                  }
                }
                """;

        server.expect(requestTo("https://evp-eu.api.checkout.com/payments"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_live_store_eu_secret_7788"))
                .andExpect(header("Cko-Idempotency-Key", "cko-pay-idem-101"))
                .andExpect(jsonPath("$.source.type").value("network_token"))
                .andExpect(jsonPath("$.source.token").value(rawDpan))
                .andExpect(jsonPath("$.source.cryptogram").value(rawCryptogram))
                .andExpect(jsonPath("$.fallback_source.type").value("card"))
                .andExpect(jsonPath("$.fallback_source.number").value(rawFallbackPan))
                .andExpect(jsonPath("$.amount").value(6500))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.capture").value(false))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        server.expect(requestTo("https://api.checkout.com/payments"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_live_store_eu_secret_7788"))
                .andExpect(header("Cko-Idempotency-Key", "cko-mit-idem-102"))
                .andExpect(jsonPath("$.source.type").value("id"))
                .andExpect(jsonPath("$.source.id").value("src_v3rde7z5rvie5j3nj6byb37n54"))
                .andExpect(jsonPath("$.payment_type").value("Recurring"))
                .andExpect(jsonPath("$.merchant_initiated").value(true))
                .andExpect(jsonPath("$.previous_payment_id").value("pay_sfy7igabmxgizmodfstqzv4jei"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        CheckoutComPaymentSource primarySource = CheckoutComPaymentSource.ofNetworkToken(
                rawDpan, "vts", 12, 2029, rawCryptogram, "05");
        CheckoutComPaymentSource fallbackCard = CheckoutComPaymentSource.ofCard(
                rawFallbackPan, 12, 2029, rawFallbackCvv, "Jia Tsang");

        CheckoutComPaymentRequest initialRequest = new CheckoutComPaymentRequest(
                primarySource,
                fallbackCard,
                6500L,
                "EUR",
                "Regular",
                false,
                "ORD-EU-101",
                null,
                null,
                false,
                null,
                new CheckoutComCustomerInfo(null, "jia@example.com", "Jia Tsang", null),
                null,
                null,
                null,
                "pc_eu_01",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                Map.of("orderType", "SUBSCRIPTION_INIT")
        );

        CheckoutComPaymentResponse initialResponse = client
                .withBaseUrl(CheckoutComProperties.liveBaseUrl("evp-eu"))
                .requestPayment(STORE_EU_AUTH, initialRequest, "cko-pay-idem-101");

        CheckoutComPaymentRequest mitRequest = new CheckoutComPaymentRequest(
                CheckoutComPaymentSource.ofInstrumentId(initialResponse.source().id()),
                null,
                6500L,
                "EUR",
                "Recurring",
                true,
                "ORD-EU-102",
                null,
                null,
                true,
                null,
                null,
                null,
                null,
                initialResponse.id(),
                "pc_eu_01",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        CheckoutComPaymentResponse mitResponse =
                client.requestPayment(STORE_EU_AUTH, mitRequest, "cko-mit-idem-102");
        server.verify();

        assertThat(initialResponse.approved()).isTrue();
        assertThat(initialResponse.status()).isEqualTo("Authorized");
        assertThat(initialResponse.source().id()).isEqualTo("src_v3rde7z5rvie5j3nj6byb37n54");
        assertThat(initialResponse.linkHref("capture"))
                .isEqualTo("https://evp-eu.api.checkout.com/payments/pay_sfy7igabmxgizmodfstqzv4jei/captures");
        assertThat(mitResponse.schemeId()).isEqualTo("489341065491658");

        assertThat(primarySource.toString()).doesNotContain(rawDpan).doesNotContain(rawCryptogram);
        assertThat(fallbackCard.toString()).doesNotContain(rawFallbackPan).doesNotContain(rawFallbackCvv);
        assertThat(initialResponse.threeDs().toString()).doesNotContain("secret_3ds_response_cryptogram");

        String logs = output.getAll();
        assertThat(logs)
                .doesNotContain(rawDpan)
                .doesNotContain(rawCryptogram)
                .doesNotContain(rawFallbackPan)
                .doesNotContain("\"cvv\":\"741\"")
                .doesNotContain("secret_3ds_response_cryptogram")
                .doesNotContain("sk_live_store_eu_secret_7788");
    }

    /**
     * 결제 단건 조회({@code GET /payments/{id}})의 {@code balances} 객체와 결제 액션 이력 조회
     * ({@code GET /payments/{id}/actions})의 최상위 JSON 배열({@code [...]})이 정확히 역직렬화되는지 검증합니다.
     */
    @Test
    void getPaymentAndGetPaymentActionsDeserializeBalancesAndTopLevelJsonArray() {
        String getPaymentJson = """
                {
                  "id": "pay_y3oqhf46pyzuxjbcn2giaqnb44",
                  "requested_on": "2026-12-27T08:00:00Z",
                  "amount": 6540,
                  "currency": "USD",
                  "payment_type": "Regular",
                  "reference": "ORD-5023-4E89",
                  "status": "Partially Captured",
                  "approved": true,
                  "balances": {
                    "total_authorized": 6540,
                    "total_voided": 0,
                    "available_to_void": 0,
                    "total_captured": 4000,
                    "available_to_capture": 2540,
                    "total_refunded": 1000,
                    "available_to_refund": 3000
                  }
                }
                """;

        String actionsArrayJson = """
                [
                  {
                    "id": "act_fd3h6evhpn3uxdoqbuu3lqnqbm",
                    "type": "Refund",
                    "processed_on": "2026-12-27T08:20:00Z",
                    "amount": 1000,
                    "approved": true,
                    "response_code": "10000",
                    "response_summary": "Approved"
                  },
                  {
                    "id": "act_gefycn3jcvuupboxfmqrhk2aym",
                    "type": "Capture",
                    "processed_on": "2026-12-27T08:10:00Z",
                    "amount": 4000,
                    "approved": true,
                    "response_code": "10000",
                    "response_summary": "Approved",
                    "processing": {
                      "acquirer_reference_number": "24021219099007452440793",
                      "acquirer_transaction_id": "00745244079"
                    },
                    "metadata": {
                      "shipping_ref": "MQIBN2"
                    }
                  }
                ]
                """;

        server.expect(requestTo("https://api.checkout.com/payments/pay_y3oqhf46pyzuxjbcn2giaqnb44"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_live_store_eu_secret_7788"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(getPaymentJson));

        server.expect(requestTo("https://api.checkout.com/payments/pay_y3oqhf46pyzuxjbcn2giaqnb44/actions"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk_live_store_eu_secret_7788"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(actionsArrayJson));

        CheckoutComPaymentResponse details =
                client.getPayment(STORE_EU_AUTH, "pay_y3oqhf46pyzuxjbcn2giaqnb44");
        CheckoutComPaymentActionsResponse actions =
                client.getPaymentActions(STORE_EU_AUTH, "pay_y3oqhf46pyzuxjbcn2giaqnb44");
        server.verify();

        assertThat(details.status()).isEqualTo("Partially Captured");
        assertThat(details.balances().totalAuthorized()).isEqualTo(6540L);
        assertThat(details.balances().totalCaptured()).isEqualTo(4000L);
        assertThat(details.balances().availableToRefund()).isEqualTo(3000L);

        assertThat(actions.items()).hasSize(2);
        assertThat(actions.items().get(0).type()).isEqualTo("Refund");
        assertThat(actions.items().get(1).type()).isEqualTo("Capture");
        assertThat(actions.items().get(1).processing().acquirerReferenceNumber())
                .isEqualTo("24021219099007452440793");
        assertThat(actions.items().get(1).metadata()).containsEntry("shipping_ref", "MQIBN2");
    }

    /**
     * 수동 부분 매입({@code NonFinal}), 전액 승인 취소({@code amount} 생략) 및 부분 환불 호출 시
     * {@code NON_NULL} 직렬화와 {@code Cko-Idempotency-Key} 조건부 헤더가 정상 동작하는지 검증합니다.
     */
    @Test
    void captureVoidAndRefundSendExpectedPayloadsAndParse202AcceptedResponses() {
        String acceptedJson = """
                {
                  "action_id": "act_y3oqhf46pyzuxjbcn2giaqnb44",
                  "reference": "ORD-ACTION-01",
                  "_links": {
                    "payment": {
                      "href": "https://api.checkout.com/payments/pay_y3oqhf46pyzuxjbcn2giaqnb44"
                    }
                  }
                }
                """;

        server.expect(requestTo("https://api.checkout.com/payments/pay_01/captures"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Cko-Idempotency-Key", "cko-cap-01"))
                .andExpect(jsonPath("$.amount").value(2500))
                .andExpect(jsonPath("$.capture_type").value("NonFinal"))
                .andExpect(jsonPath("$.reference").value("CAP-REF-01"))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(acceptedJson));

        server.expect(requestTo("https://api.checkout.com/payments/pay_01/voids"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"reference\":\"VOID-FULL-01\"}", true))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(acceptedJson));

        server.expect(requestTo("https://api.checkout.com/payments/pay_01/refunds"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Cko-Idempotency-Key", "cko-ref-01"))
                .andExpect(jsonPath("$.amount").value(1000))
                .andExpect(jsonPath("$.reference").value("REF-PARTIAL-01"))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(acceptedJson));

        CheckoutComActionAcceptedResponse captured = client.capturePayment(
                STORE_EU_AUTH,
                "pay_01",
                CheckoutComCaptureRequest.partial(2500L, "NonFinal", "CAP-REF-01"),
                "cko-cap-01"
        );
        CheckoutComActionAcceptedResponse voided = client.voidPayment(
                STORE_EU_AUTH,
                "pay_01",
                CheckoutComVoidRequest.full("VOID-FULL-01"),
                null
        );
        CheckoutComActionAcceptedResponse refunded = client.refundPayment(
                STORE_EU_AUTH,
                "pay_01",
                CheckoutComRefundRequest.partial(1000L, "REF-PARTIAL-01"),
                "cko-ref-01"
        );
        server.verify();

        assertThat(captured.actionId()).isEqualTo("act_y3oqhf46pyzuxjbcn2giaqnb44");
        assertThat(voided.links().get("payment").href())
                .isEqualTo("https://api.checkout.com/payments/pay_y3oqhf46pyzuxjbcn2giaqnb44");
        assertThat(refunded.reference()).isEqualTo("ORD-ACTION-01");
    }

    /**
     * 422 검증 오류 응답 수신 시 {@code request_id}, {@code error_type} 및 세부 {@code error_codes}가
     * 모두 {@link CheckoutComApiException}에 보존되고 {@link CheckoutComApiException#matches}로
     * 상위 유형과 세부 코드 양쪽 모두 매칭할 수 있는지 검증합니다.
     */
    @Test
    void requestPaymentMaps422ValidationErrorWithRequestIdAndDetailedErrorCodes() {
        String errorJson = """
                {
                  "request_id": "0HL80RJLS76I7",
                  "error_type": "request_invalid",
                  "error_codes": [
                    "payment_source_required",
                    "currency_invalid"
                  ]
                }
                """;

        server.expect(requestTo("https://api.checkout.com/payments"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(errorJson));

        CheckoutComPaymentRequest invalidRequest = new CheckoutComPaymentRequest(
                null, null, 1000L, "ZZZ", null, null, "ORD-INVALID", null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> client.requestPayment(STORE_EU_AUTH, invalidRequest, null))
                .isInstanceOf(CheckoutComApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    CheckoutComApiException apiEx = (CheckoutComApiException) ex;
                    assertThat(apiEx.getHttpStatus().value()).isEqualTo(422);
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.getRequestId()).isEqualTo("0HL80RJLS76I7");
                    assertThat(apiEx.getErrorCode()).isEqualTo("request_invalid");
                    assertThat(apiEx.getErrorCodes())
                            .containsExactly("payment_source_required", "currency_invalid");
                    assertThat(apiEx.matches(CheckoutComErrorCode.REQUEST_INVALID)).isTrue();
                    assertThat(apiEx.matches(CheckoutComErrorCode.PAYMENT_SOURCE_REQUIRED)).isTrue();
                    assertThat(apiEx.matches(CheckoutComErrorCode.CURRENCY_INVALID)).isTrue();
                    assertThat(apiEx.resolveKnownErrorCode()).isEqualTo(CheckoutComErrorCode.REQUEST_INVALID);
                });

        server.verify();
    }

    /**
     * 경로 탐색 문자를 포함한 {@code paymentId}를 즉시 거부하고, 타임아웃 시 예외 원인에 포함된
     * 카드 번호({@code number})와 토큰({@code token})을 마스킹·제거하는지 검증합니다.
     */
    @Test
    void rejectsUnsafePaymentIdAndMasksCardNumberInTransportFailure() {
        assertThatThrownBy(() -> client.getPayment(STORE_EU_AUTH, "pay_1/../admin"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("paymentId");

        assertThatThrownBy(() -> client.voidPayment(
                STORE_EU_AUTH, "pay_1\\void", CheckoutComVoidRequest.full("R1"), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("paymentId");

        server.expect(requestTo("https://api.checkout.com/payments"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException(
                            "Timeout sending {\"number\":\"4500622868300003\",\"token\":\"tok_secret_999\"}");
                });

        CheckoutComPaymentRequest paymentRequest = new CheckoutComPaymentRequest(
                CheckoutComPaymentSource.ofToken("tok_secret_999"),
                null, 1000L, "USD", null, null, "ORD-TIMEOUT", null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null
        );

        assertThatThrownBy(() -> client.requestPayment(STORE_EU_AUTH, paymentRequest, null))
                .isInstanceOf(CheckoutComTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("[MASKED]")
                            .doesNotContain("4500622868300003")
                            .doesNotContain("tok_secret_999");
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }

    /**
     * 단일 {@link CheckoutComPaymentClient} Bean에서 {@code forEnvironment} 및 {@code forSubdomain}을 통해
     * 샌드박스/운영 기본 도메인과 가맹점 고유 서브도메인으로 요청마다 정확히 라우팅되는지 검증합니다.
     */
    @Test
    void switchesBetweenSandboxAndLiveAndSubdomainEndpointsUsingForEnvironmentAndForSubdomain() {
        String paymentJson = """
                {
                  "id": "pay_env_01",
                  "amount": 1500,
                  "currency": "USD",
                  "approved": true,
                  "status": "Authorized"
                }
                """;

        server.expect(requestTo("https://api.sandbox.checkout.com/payments/pay_env_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(paymentJson));

        server.expect(requestTo("https://api.checkout.com/payments/pay_env_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(paymentJson));

        server.expect(requestTo("https://store-kr.api.sandbox.checkout.com/payments/pay_env_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(paymentJson));

        server.expect(requestTo("https://store-kr.api.checkout.com/payments/pay_env_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(paymentJson));

        var sandboxEnv = com.nebp.pginterface.v2.core.http.EndpointEnvironment.SANDBOX;
        var liveEnv = com.nebp.pginterface.v2.core.http.EndpointEnvironment.LIVE;

        assertThat(client.forEnvironment(sandboxEnv).getPayment(STORE_EU_AUTH, "pay_env_01").id())
                .isEqualTo("pay_env_01");
        assertThat(client.forEnvironment(liveEnv).getPayment(STORE_EU_AUTH, "pay_env_01").id())
                .isEqualTo("pay_env_01");
        assertThat(client.forSubdomain("store-kr", sandboxEnv).getPayment(STORE_EU_AUTH, "pay_env_01").id())
                .isEqualTo("pay_env_01");
        assertThat(client.forSubdomain("store-kr", liveEnv).getPayment(STORE_EU_AUTH, "pay_env_01").id())
                .isEqualTo("pay_env_01");

        server.verify();
    }
}
