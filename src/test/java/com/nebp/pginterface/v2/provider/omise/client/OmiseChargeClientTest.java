package com.nebp.pginterface.v2.provider.omise.client;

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
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.omise.config.OmiseRestClientConfig;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseApiException;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseErrorCode;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseTransportException;
import com.nebp.pginterface.v2.provider.omise.request.OmiseChargeCaptureRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseChargeCreateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseRefundCreateRequest;
import com.nebp.pginterface.v2.provider.omise.response.OmiseChargeResponse;
import com.nebp.pginterface.v2.provider.omise.response.OmiseRefundResponse;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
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
 * {@link OmiseChargeClient}와 {@link OmiseRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(OmiseChargeClient.class)
@Import(OmiseRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.omise.base-url=https://api.omise.co"
})
@ExtendWith(OutputCaptureExtension.class)
class OmiseChargeClientTest {

    private static final String RAW_SECRET_TH = "skey_test_storeth99887766";
    private static final BasicAuth STORE_TH_AUTH = BasicAuth.of(RAW_SECRET_TH);

    @Autowired
    private OmiseChargeClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 일회용 카드 토큰({@code tokn_...}) 기반 3DS 카드 승인 요청 시 {@code Omise-Version: 2019-05-29},
     * {@code BasicAuth(skey_...:)} 및 {@code ref_id}가 전송되고, {@code authorize_uri} 응답 역직렬화와
     * 시크릿 키·일회용 카드 토큰 마스킹이 수행되는지 검증합니다.
     */
    @Test
    void createChargeSendsOmiseVersionAndMasksSecretKeyAndCardToken(CapturedOutput output) {
        String rawCardToken = "tokn_test_4xvpea0ifwajbx3f873";
        String responseJson = """
                {
                  "object": "charge",
                  "id": "chrg_test_60kwirza97rghqqpcfd",
                  "livemode": false,
                  "location": "/charges/chrg_test_60kwirza97rghqqpcfd",
                  "amount": 100000,
                  "authorized_amount": 100000,
                  "captured_amount": 0,
                  "refunded_amount": 0,
                  "currency": "THB",
                  "status": "pending",
                  "authorized": false,
                  "capturable": false,
                  "capture": false,
                  "paid": false,
                  "reversible": false,
                  "reversed": false,
                  "authorize_uri": "https://api.omise.co/payments/paym_test_01/authorize",
                  "return_uri": "https://pay.example.com/omise/return",
                  "ref_id": "omise-ref-20261227-01",
                  "card": {
                    "object": "card",
                    "id": "card_test_no1t4tnemucod0e51mo",
                    "brand": "Visa",
                    "last_digits": "4242",
                    "expiration_month": 12,
                    "expiration_year": 2029
                  },
                  "futureUnknownField": "ignored"
                }
                """;

        server.expect(requestTo("https://api.omise.co/charges"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader(RAW_SECRET_TH)))
                .andExpect(header("Omise-Version", "2019-05-29"))
                .andExpect(jsonPath("$.amount").value(100000))
                .andExpect(jsonPath("$.currency").value("THB"))
                .andExpect(jsonPath("$.card").value(rawCardToken))
                .andExpect(jsonPath("$.capture").value(false))
                .andExpect(jsonPath("$.return_uri").value("https://pay.example.com/omise/return"))
                .andExpect(jsonPath("$.ref_id").value("omise-ref-20261227-01"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        OmiseChargeCreateRequest request = OmiseChargeCreateRequest.ofToken(
                100000L,
                "THB",
                rawCardToken,
                false,
                "https://pay.example.com/omise/return",
                "omise-ref-20261227-01"
        );

        OmiseChargeResponse response = client.createCharge(STORE_TH_AUTH, request);
        server.verify();

        assertThat(response.id()).isEqualTo("chrg_test_60kwirza97rghqqpcfd");
        assertThat(response.status()).isEqualTo("pending");
        assertThat(response.authorizeUri()).isEqualTo("https://api.omise.co/payments/paym_test_01/authorize");
        assertThat(response.card().lastDigits()).isEqualTo("4242");
        assertThat(request.toString()).doesNotContain(rawCardToken);

        String logs = output.getAll();
        assertThat(logs)
                .doesNotContain(RAW_SECRET_TH)
                .doesNotContain(rawCardToken);
    }

    /**
     * 저장 고객 카드 재결제, 단건 조회, 전액·부분 수동 매입, 미매입 승인 역거래(Reverse) 및
     * 환불 생성·조회가 공식 엔드포인트와 1:1로 매핑되는지 검증합니다.
     */
    @Test
    void supportsStoredCardChargeLifecycleCaptureReverseAndRefunds() {
        String chargeSuccessJson = """
                {
                  "object": "charge",
                  "id": "chrg_test_lifecycle_01",
                  "amount": 50000,
                  "authorized_amount": 50000,
                  "captured_amount": 30000,
                  "currency": "THB",
                  "status": "successful",
                  "authorized": true,
                  "paid": true,
                  "reversed": false,
                  "customer": "cust_test_01",
                  "refunds": {
                    "object": "list",
                    "data": [],
                    "total": 0
                  }
                }
                """;

        String reversedChargeJson = """
                {
                  "object": "charge",
                  "id": "chrg_test_rev_02",
                  "amount": 20000,
                  "currency": "THB",
                  "status": "reversed",
                  "authorized": true,
                  "paid": false,
                  "reversed": true
                }
                """;

        String refundJson = """
                {
                  "object": "refund",
                  "id": "rfnd_test_01",
                  "amount": 10000,
                  "currency": "THB",
                  "charge": "chrg_test_lifecycle_01",
                  "voided": false,
                  "status": "closed",
                  "reason": "customer_cancel",
                  "ref_id": "rfnd-ref-01"
                }
                """;

        server.expect(requestTo("https://api.omise.co/charges"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.customer").value("cust_test_01"))
                .andExpect(jsonPath("$.card").value("card_test_01"))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(chargeSuccessJson));

        server.expect(requestTo("https://api.omise.co/charges/chrg_test_lifecycle_01"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Omise-Version", "2019-05-29"))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(chargeSuccessJson));

        server.expect(requestTo("https://api.omise.co/charges/chrg_test_lifecycle_01/capture"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(chargeSuccessJson));

        server.expect(requestTo("https://api.omise.co/charges/chrg_test_lifecycle_01/capture"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.capture_amount").value(30000))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(chargeSuccessJson));

        server.expect(requestTo("https://api.omise.co/charges/chrg_test_rev_02/reverse"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(reversedChargeJson));

        server.expect(requestTo("https://api.omise.co/charges/chrg_test_lifecycle_01/refunds"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.amount").value(10000))
                .andExpect(jsonPath("$.reason").value("customer_cancel"))
                .andExpect(jsonPath("$.ref_id").value("rfnd-ref-01"))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(refundJson));

        server.expect(requestTo("https://api.omise.co/charges/chrg_test_lifecycle_01/refunds/rfnd_test_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(refundJson));

        OmiseChargeResponse created = client.createCharge(
                STORE_TH_AUTH,
                OmiseChargeCreateRequest.ofCustomerCard(50000L, "THB", "cust_test_01", "card_test_01", false, "ref-1")
        );
        OmiseChargeResponse fetched = client.getCharge(STORE_TH_AUTH, created.id());
        OmiseChargeResponse fullCaptured = client.captureCharge(STORE_TH_AUTH, created.id());
        OmiseChargeResponse partialCaptured = client.captureCharge(
                STORE_TH_AUTH, created.id(), OmiseChargeCaptureRequest.partial(30000L));
        OmiseChargeResponse reversed = client.reverseCharge(STORE_TH_AUTH, "chrg_test_rev_02");
        OmiseRefundResponse refunded = client.createRefund(
                STORE_TH_AUTH, created.id(), OmiseRefundCreateRequest.of(10000L, "customer_cancel", "rfnd-ref-01"));
        OmiseRefundResponse fetchedRefund = client.getRefund(STORE_TH_AUTH, created.id(), refunded.id());
        server.verify();

        assertThat(fetched.customer()).isEqualTo("cust_test_01");
        assertThat(fullCaptured.paid()).isTrue();
        assertThat(partialCaptured.capturedAmount()).isEqualTo(30000L);
        assertThat(reversed.reversed()).isTrue();
        assertThat(fetchedRefund.id()).isEqualTo("rfnd_test_01");
        assertThat(fetchedRefund.amount()).isEqualTo(10000L);
    }

    /**
     * 오미세 400 오류 본문에 일회용 토큰이 에코되더라도 {@link OmiseApiException}에서
     * {@code code}, {@code location}은 보존되고 토큰 평문은 {@code tokn_[MASKED]}로 마스킹되는지 검증합니다.
     */
    @Test
    void mapsErrorObjectAndMasksEchoedTokenInErrorMessage() {
        String rawEchoedToken = "tokn_test_echoedSecretToken777";
        String errorJson = """
                {
                  "object": "error",
                  "location": "https://www.omise.co/api-errors#invalid-card-token",
                  "code": "invalid_card_token",
                  "message": "token %s was not found"
                }
                """.formatted(rawEchoedToken);

        server.expect(requestTo("https://api.omise.co/charges"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(errorJson));

        assertThatThrownBy(() -> client.createCharge(
                STORE_TH_AUTH,
                OmiseChargeCreateRequest.ofToken(1000L, "THB", rawEchoedToken, true, null, null)))
                .isInstanceOf(OmiseApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    OmiseApiException apiEx = (OmiseApiException) ex;
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.matches(OmiseErrorCode.INVALID_CARD_TOKEN)).isTrue();
                    assertThat(apiEx.resolveKnownErrorCode()).isEqualTo(OmiseErrorCode.INVALID_CARD_TOKEN);
                    assertThat(apiEx.getErrorLocation())
                            .isEqualTo("https://www.omise.co/api-errors#invalid-card-token");
                    assertThat(apiEx.getErrorMessage())
                            .contains("tokn_[MASKED]")
                            .doesNotContain(rawEchoedToken);
                });

        server.verify();
    }

    /**
     * 경로 탐색 문자를 차단하고 타임아웃 발생 시 예외 메시지의 {@code skey_...} 및 {@code tokn_...}를
     * 마스킹하며 오염된 원인 예외를 제거하는지 검증합니다.
     */
    @Test
    void rejectsPathTraversalAndMasksSecretKeyInTransportFailure() {
        assertThatThrownBy(() -> client.getCharge(STORE_TH_AUTH, "../customers"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("chargeId");

        assertThatThrownBy(() -> client.getRefund(STORE_TH_AUTH, "chrg_1", "rfnd_1/.."))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("refundId");

        server.expect(requestTo("https://api.omise.co/charges"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException(
                            "Timeout with key skey_live_secretLeak999 and token tokn_live_tokenLeak888");
                });

        assertThatThrownBy(() -> client.createCharge(
                STORE_TH_AUTH,
                OmiseChargeCreateRequest.ofToken(1000L, "THB", "tokn_test_ok123", true, null, null)))
                .isInstanceOf(OmiseTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("skey_[MASKED]")
                            .contains("tokn_[MASKED]")
                            .doesNotContain("skey_live_secretLeak999")
                            .doesNotContain("tokn_live_tokenLeak888");
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }

    private static String expectedBasicHeader(String secretKey) {
        String raw = secretKey + ":";
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
