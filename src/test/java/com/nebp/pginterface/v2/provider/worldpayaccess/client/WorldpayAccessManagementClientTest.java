package com.nebp.pginterface.v2.provider.worldpayaccess.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessRestClientConfig;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessErrorCode;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessSequenceInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValueInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessCancelRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessIncrementalAuthRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialCancelRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialRefundRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialSettleRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessManagementResponse;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessPaymentResponse;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessQueryResponse;
import java.net.URI;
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
 * {@link WorldpayAccessManagementClient}의 HATEOAS 링크 기반 결제 상태 조회, 매입, 취소, 환불,
 * 역거래 및 증액 승인 호출을 {@code @RestClientTest}로 검증하는 슬라이스 테스트입니다.
 */
@RestClientTest(WorldpayAccessManagementClient.class)
@Import(WorldpayAccessRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.worldpayaccess.base-url=https://access.worldpay.com"
})
@ExtendWith(OutputCaptureExtension.class)
class WorldpayAccessManagementClientTest {

    private static final BasicAuth AUTH = BasicAuth.of("wp_mgmt_user", "wp_mgmt_secret");
    private static final String LINK_DATA = "eyJrIjoxLCJkIjoiTUdNVF9MSU5L%2Babc%3D%3D";
    private static final String BASE_PAYMENT_HREF =
            "https://try.access.worldpay.com/api/payments/" + LINK_DATA;

    @Autowired
    private WorldpayAccessManagementClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * {@code queryPayment}, {@code settle}, {@code partialSettle}가 사전 인코딩된 HATEOAS {@code href}를
     * 재인코딩 없이 호출하고 응답 및 로그 마스킹 규칙을 준수하는지 검증합니다.
     */
    @Test
    void querySettleAndPartialSettleExecuteVerbatimHateoasUris(CapturedOutput output) {
        String settleHref = BASE_PAYMENT_HREF + "/settlements";
        String partialSettleHref = BASE_PAYMENT_HREF + "/partialSettlements";

        server.expect(requestTo(URI.create(BASE_PAYMENT_HREF)))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader()))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andRespond(withSuccess("""
                        {
                          "lastEvent": "Authorized",
                          "paymentId": "payI-mgmt-01",
                          "_links": { "self": { "href": "%s" } },
                          "_actions": {
                            "settlePayment": { "href": "%s", "method": "POST" },
                            "partiallySettlePayment": { "href": "%s", "method": "POST" }
                          }
                        }
                        """.formatted(BASE_PAYMENT_HREF, settleHref, partialSettleHref),
                        MediaType.APPLICATION_JSON));

        server.expect(requestTo(URI.create(settleHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "outcome": "sentForSettlement",
                                  "paymentId": "payI-mgmt-01",
                                  "_links": { "self": { "href": "%s" } }
                                }
                                """.formatted(BASE_PAYMENT_HREF)));

        server.expect(requestTo(URI.create(partialSettleHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.value.currency").value("GBP"))
                .andExpect(jsonPath("$.value.amount").value(500))
                .andExpect(jsonPath("$.reference").value("part-settle-01"))
                .andExpect(jsonPath("$.sequence.number").value(1))
                .andExpect(jsonPath("$.sequence.total").value(2))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "outcome": "sentForSettlement",
                                  "paymentId": "payI-mgmt-01"
                                }
                                """));

        WorldpayAccessQueryResponse queried = client.queryPayment(AUTH, BASE_PAYMENT_HREF);
        assertThat(queried.lastEvent()).isEqualTo("Authorized");
        assertThat(queried.selfHref()).isEqualTo(BASE_PAYMENT_HREF);

        WorldpayAccessManagementResponse settled = client.settle(AUTH, queried.actionHref("settlePayment"));
        assertThat(settled.outcome()).isEqualTo("sentForSettlement");
        assertThat(settled.selfHref()).isEqualTo(BASE_PAYMENT_HREF);

        WorldpayAccessManagementResponse partialSettled = client.partialSettle(
                AUTH,
                queried.actionHref("partiallySettlePayment"),
                new WorldpayAccessPartialSettleRequest(
                        WorldpayAccessValueInfo.of("GBP", 500L),
                        "part-settle-01",
                        WorldpayAccessSequenceInfo.of(1, 2)
                )
        );
        assertThat(partialSettled.outcome()).isEqualTo("sentForSettlement");
        server.verify();

        assertThat(output.getAll())
                .contains("/api/payments/[MASKED]")
                .doesNotContain("TUdNVF9MSU5L")
                .doesNotContain("wp_mgmt_secret");
    }

    /**
     * 전액 취소(본문 없음·참조번호 포함), 부분 취소, 전액 환불, 부분 환불, 역거래 및 증액 승인이
     * 각 HATEOAS 링크에 1:1로 호출되는지 검증합니다.
     */
    @Test
    void cancelRefundReverseAndIncrementalAuthorizeExecuteCorrectPayloads() {
        String cancelHref = BASE_PAYMENT_HREF + "/cancellations";
        String partialCancelHref = BASE_PAYMENT_HREF + "/partialCancellations";
        String refundHref = BASE_PAYMENT_HREF + "/refunds";
        String partialRefundHref = BASE_PAYMENT_HREF + "/partialRefunds";
        String reverseHref = BASE_PAYMENT_HREF + "/reversals";
        String incrementalHref = "https://api.access.worldpay.com/api/payments/" + LINK_DATA + "/incrementalAuthorizations";

        server.expect(requestTo(URI.create(cancelHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"outcome\":\"sentForCancellation\"}"));

        server.expect(requestTo(URI.create(cancelHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.reference").value("full-cancel-ref-1"))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"outcome\":\"sentForCancellation\"}"));

        server.expect(requestTo(URI.create(partialCancelHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.value.amount").value(300))
                .andExpect(jsonPath("$.reference").value("part-cancel-ref-1"))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"outcome\":\"sentForCancellation\"}"));

        server.expect(requestTo(URI.create(refundHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"outcome\":\"sentForRefund\"}"));

        server.expect(requestTo(URI.create(partialRefundHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.value.amount").value(250))
                .andExpect(jsonPath("$.reference").value("part-refund-ref-1"))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"outcome\":\"sentForPartialRefund\"}"));

        server.expect(requestTo(URI.create(reverseHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"outcome\":\"sentForReversal\"}"));

        server.expect(requestTo(URI.create(incrementalHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.value.currency").value("GBP"))
                .andExpect(jsonPath("$.value.amount").value(600))
                .andRespond(withStatus(HttpStatus.ACCEPTED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "outcome": "authorized",
                                  "amounts": { "totalAuthorized": 1600, "currency": "GBP" }
                                }
                                """));

        assertThat(client.cancel(AUTH, cancelHref).outcome()).isEqualTo("sentForCancellation");
        assertThat(client.cancel(AUTH, cancelHref, new WorldpayAccessCancelRequest("full-cancel-ref-1")).outcome())
                .isEqualTo("sentForCancellation");
        assertThat(client.partialCancel(
                AUTH,
                partialCancelHref,
                new WorldpayAccessPartialCancelRequest(WorldpayAccessValueInfo.of("GBP", 300L), "part-cancel-ref-1")
        ).outcome()).isEqualTo("sentForCancellation");
        assertThat(client.refund(AUTH, refundHref).outcome()).isEqualTo("sentForRefund");
        assertThat(client.partialRefund(
                AUTH,
                partialRefundHref,
                new WorldpayAccessPartialRefundRequest(WorldpayAccessValueInfo.of("GBP", 250L), "part-refund-ref-1")
        ).outcome()).isEqualTo("sentForPartialRefund");
        assertThat(client.reverse(AUTH, reverseHref).outcome()).isEqualTo("sentForReversal");

        WorldpayAccessPaymentResponse incremental = client.incrementalAuthorize(
                AUTH,
                incrementalHref,
                new WorldpayAccessIncrementalAuthRequest(WorldpayAccessValueInfo.of("GBP", 600L))
        );
        assertThat(incremental.outcome()).isEqualTo("authorized");
        assertThat(incremental.amounts().totalAuthorized()).isEqualTo(1600L);
        server.verify();
    }

    /**
     * 허용되지 않은 호스트 링크 차단 및 500 서버 오류의 {@link WorldpayAccessApiException} 변환을 검증합니다.
     */
    @Test
    void managementClientRejectsForeignOriginAndMaps500ServerError() {
        assertThatThrownBy(() -> client.settle(AUTH, "https://attacker.example.org/api/payments/123/settlements"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("settleHref");

        String settleHref = BASE_PAYMENT_HREF + "/settlements";
        server.expect(requestTo(URI.create(settleHref)))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                        .header("WP-CorrelationId", "corr-500-xyz")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "errorName": "internalErrorOccurred",
                                  "message": "An unexpected internal error occurred"
                                }
                                """));

        assertThatThrownBy(() -> client.settle(AUTH, settleHref))
                .isInstanceOf(WorldpayAccessApiException.class)
                .satisfies(ex -> {
                    WorldpayAccessApiException apiEx = (WorldpayAccessApiException) ex;
                    assertThat(apiEx.is5xxServerError()).isTrue();
                    assertThat(apiEx.matches(WorldpayAccessErrorCode.INTERNAL_ERROR_OCCURRED)).isTrue();
                    assertThat(apiEx.getCorrelationId()).isEqualTo("corr-500-xyz");
                });

        server.verify();
    }

    private static String expectedBasicHeader() {
        String raw = "wp_mgmt_user:wp_mgmt_secret";
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
