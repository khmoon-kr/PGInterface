package com.nebp.pginterface.v2.provider.naverpay.client;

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

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayAuth;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayRestClientConfig;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayApiException;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayErrorCode;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayTransportException;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayProductItem;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayApplyRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayCancelRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayCashReceiptRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayHistoryQueryRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayPurchaseConfirmRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayApplyResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayCancelResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayCashReceiptResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayHistoryResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayPurchaseConfirmResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayReserveResponse;
import java.net.SocketTimeoutException;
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
 * {@link NaverPayPaymentClient}와 {@link NaverPayRestClientConfig}의 단건결제 7종 API 호출,
 * Live/Sandbox/Partner 동적 URL 전환, Form-UrlEncoded/JSON 혼용 인코딩, HTTP 200 내 실패 코드 변환 및
 * Zero-Leak 마스킹을 {@code @RestClientTest}로 검증하는 슬라이스 테스트입니다.
 */
@RestClientTest(NaverPayPaymentClient.class)
@Import(NaverPayRestClientConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class NaverPayPaymentClientTest {

    private static final String CLIENT_SECRET = "npay_secret_store_kr_998877";
    private static final HttpAuth STORE_AUTH =
            NaverPayAuth.of("npay_client_id_01", CLIENT_SECRET, "chain_group_kr_01");

    @Autowired
    private NaverPayPaymentClient client;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void executesReserveApplyCancelHistoryCashReceiptAndPurchaseConfirmAcrossSandboxAndLive(CapturedOutput output) {
        String rawUserIdentifier = "t1GLYqqJ05MnViYdR/GdMDpzdocRclgTL4mBLn0R1Ls=";
        String rawCardNo = "4658-****-****-1234";

        // 1. reservePayment (SANDBOX, JSON)
        server.expect(requestTo("https://dev-pay.paygate.naver.com/naverpay-partner/naverpay/payments/v2/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Naver-Client-Id", "npay_client_id_01"))
                .andExpect(header("X-Naver-Client-Secret", CLIENT_SECRET))
                .andExpect(header("X-NaverPay-Chain-Id", "chain_group_kr_01"))
                .andExpect(header("X-NaverPay-Idempotency-Key", "idem-npay-res-01"))
                .andExpect(jsonPath("$.merchantPayKey").value("ORD-NPAY-01"))
                .andExpect(jsonPath("$.totalPayAmount").value(15000))
                .andRespond(withSuccess("""
                        {"code":"Success","message":"성공","body":{"reserveId":"RES_NPAY_20261228_01"}}
                        """, MediaType.APPLICATION_JSON));

        // 2. applyPayment (LIVE, Form-UrlEncoded)
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v2.2/apply/payment"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", containsString("application/x-www-form-urlencoded")))
                .andExpect(header("X-NaverPay-Idempotency-Key", "idem-npay-apply-01"))
                .andExpect(content().string("paymentId=20261228NP100001"))
                .andRespond(withSuccess("""
                        {
                          "code": "Success",
                          "message": "성공",
                          "body": {
                            "paymentId": "20261228NP100001",
                            "detail": {
                              "paymentId": "20261228NP100001",
                              "payHistId": "20261228NP100002",
                              "merchantPayKey": "ORD-NPAY-01",
                              "admissionState": "SUCCESS",
                              "totalPayAmount": 15000,
                              "primaryPayMeans": "CARD",
                              "cardNo": "%s",
                              "userIdentifier": "%s"
                            }
                          }
                        }
                        """.formatted(rawCardNo, rawUserIdentifier), MediaType.APPLICATION_JSON));

        // 3. cancelPayment accepting CancelNotComplete as valid accepted cancel
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v1/cancel"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("paymentId=20261228NP100001")))
                .andExpect(content().string(containsString("cancelAmount=5000")))
                .andRespond(withSuccess("""
                        {
                          "code": "CancelNotComplete",
                          "message": "원천사 지연으로 자동 재처리 예정",
                          "body": {
                            "paymentId": "20261228NP100001",
                            "payHistId": "20261228NP100009",
                            "primaryPayMeans": "CARD",
                            "primaryPayCancelAmount": 5000,
                            "totalRestAmount": 10000,
                            "cancelYmdt": "20261228101500"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        // 4. getPaymentHistoryById (v2.3 JSON)
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v2.3/list/history/20261228NP100001"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.rowsPerPage").value(50))
                .andRespond(withSuccess("""
                        {
                          "code": "Success",
                          "message": "성공",
                          "body": {
                            "list": [{"paymentId":"20261228NP100001","payHistId":"20261228NP100002","admissionState":"SUCCESS","totalPayAmount":15000}],
                            "totalCount": 1,
                            "responseCount": 1,
                            "totalPageCount": 1,
                            "currentPageNumber": 1
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        // 5. listPaymentHistory (custom partner prefix on SANDBOX)
        server.expect(requestTo("https://dev-pay.paygate.naver.com/partner-mall-01/naverpay/payments/v2.3/list/history"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.startTime").value("20261201000000"))
                .andRespond(withSuccess("""
                        {"code":"Success","message":"성공","body":{"list":[],"totalCount":0,"responseCount":0,"totalPageCount":0,"currentPageNumber":1}}
                        """, MediaType.APPLICATION_JSON));

        // 6. getCashReceiptAmount
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v2/receipt/cash-amount"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.paymentIds[0]").value("20261228NP100001"))
                .andRespond(withSuccess("""
                        {"code":"Success","message":"성공","body":[{"paymentId":"20261228NP100001","resultCode":"Success","resultMessage":"성공","cashReceiptAmount":{"totalCashAmount":15000,"supplyCashAmount":13637,"vatCashAmount":1363}}]}
                        """, MediaType.APPLICATION_JSON));

        // 7. confirmPurchase
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v1/purchase-confirm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string("paymentId=20261228NP100001&requester=2"))
                .andRespond(withSuccess("""
                        {"code":"Success","message":"성공","body":{"paymentId":"20261228NP100001","confirmTime":"20261228103000"}}
                        """, MediaType.APPLICATION_JSON));

        NaverPayReserveRequest reserveReq = new NaverPayReserveRequest(
                "2", "ORD-NPAY-01", null, "USER-HASH-01", "LG 무선청소기", 1,
                15000L, 15000L, 0L, null, "https://pay.example.com/npay/return",
                "홍길동", "19900101", false, null, null,
                List.of(new NaverPayProductItem("PRODUCT", "GENERAL", "SKU-01", "LG 무선청소기", null, null, null, null, 1)),
                null
        );

        NaverPayReserveResponse reserveRes = client
                .forEnvironment(EndpointEnvironment.SANDBOX)
                .reservePayment(STORE_AUTH, reserveReq, "idem-npay-res-01");
        assertThat(reserveRes.body().reserveId()).isEqualTo("RES_NPAY_20261228_01");

        NaverPayApplyResponse applyRes = client
                .forEnvironment(EndpointEnvironment.LIVE)
                .applyPayment(STORE_AUTH, NaverPayApplyRequest.of("20261228NP100001"), "idem-npay-apply-01");
        assertThat(applyRes.body().detail().totalPayAmount()).isEqualTo(15000L);

        NaverPayCancelResponse cancelRes = client.cancelPayment(
                STORE_AUTH,
                NaverPayCancelRequest.ofMerchant("20261228NP100001", 5000L, "부분 취소", 5000L, 0L),
                "idem-npay-cancel-01"
        );
        assertThat(cancelRes.isCancelNotComplete()).isTrue();
        assertThat(cancelRes.body().totalRestAmount()).isEqualTo(10000L);

        NaverPayHistoryResponse histById = client.getPaymentHistoryById(
                STORE_AUTH, "20261228NP100001", NaverPayHistoryQueryRequest.defaultForPaymentId());
        assertThat(histById.body().list()).hasSize(1);

        NaverPayHistoryResponse histPeriod = client
                .forPartner("partner-mall-01", EndpointEnvironment.SANDBOX)
                .listPaymentHistory(STORE_AUTH, NaverPayHistoryQueryRequest.ofPeriod("20261201000000", "20261228235959"));
        assertThat(histPeriod.body().totalCount()).isZero();

        NaverPayCashReceiptResponse cashRes = client.getCashReceiptAmount(
                STORE_AUTH, NaverPayCashReceiptRequest.ofSingle("20261228NP100001"));
        assertThat(cashRes.body().get(0).cashReceiptAmount().totalCashAmount()).isEqualTo(15000L);

        NaverPayPurchaseConfirmResponse confirmRes = client.confirmPurchase(
                STORE_AUTH, NaverPayPurchaseConfirmRequest.ofMerchant("20261228NP100001"), "idem-confirm-01");
        assertThat(confirmRes.body().confirmTime()).isEqualTo("20261228103000");

        // Zero-Leak checks across logs and toString()
        assertThat(STORE_AUTH.toString()).doesNotContain(CLIENT_SECRET);
        assertThat(reserveReq.toString()).doesNotContain("홍길동").doesNotContain("19900101");
        assertThat(applyRes.toString()).doesNotContain(rawCardNo).doesNotContain(rawUserIdentifier);
        assertThat(output.getAll())
                .doesNotContain(CLIENT_SECRET)
                .doesNotContain(rawCardNo)
                .doesNotContain(rawUserIdentifier)
                .doesNotContain("19900101");

        server.verify();
    }

    @Test
    void convertsHttp200BusinessFailureHttp409ConflictTransportTimeoutAndRejectsPathTraversal() {
        assertThatThrownBy(() -> client.getPaymentHistoryById(
                STORE_AUTH, "20261228NP1/../admin", NaverPayHistoryQueryRequest.defaultForPaymentId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("paymentId");

        assertThatThrownBy(() -> client.withBaseUrl("https://attacker.example.com"))
                .isInstanceOf(IllegalArgumentException.class);

        // 1. HTTP 200 OK with code="Fail" -> NaverPayApiException (businessReplyError = true)
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v2.2/apply/payment"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.OK)
                        .header("X-NaverPay-Idempotency-Key", "idem-fail-200")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {
                                  "code": "Fail",
                                  "message": "3000/통장잔액이 결제금액보다 부족합니다.",
                                  "error": {"type": "insufficient_funds"}
                                }
                                """));

        // 2. HTTP 409 Conflict -> NaverPayApiException (isIdempotentConflict = true)
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v2.2/apply/payment"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .header("X-NaverPay-Idempotency-Key", "idem-dup-409")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"code":"AlreadyOnGoing","message":"이미 결제가 진행 중입니다."}
                                """));

        // 3. Transport timeout leaking userIdentifier in cause -> masked and cause dropped
        String leakedUserId = "secretUserIdentifierHash12345=";
        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/v2.2/apply/payment"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException("Timeout reading {\"userIdentifier\":\"" + leakedUserId + "\"}");
                });

        assertThatThrownBy(() -> client.applyPayment(
                STORE_AUTH, NaverPayApplyRequest.of("20261228NP99"), "idem-fail-200"))
                .isInstanceOf(NaverPayApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    NaverPayApiException apiEx = (NaverPayApiException) ex;
                    assertThat(apiEx.isBusinessReplyError()).isTrue();
                    assertThat(apiEx.matches(NaverPayErrorCode.FAIL)).isTrue();
                    assertThat(apiEx.getErrorType()).isEqualTo("insufficient_funds");
                    assertThat(apiEx.getIdempotencyKey()).isEqualTo("idem-fail-200");
                });

        assertThatThrownBy(() -> client.applyPayment(
                STORE_AUTH, NaverPayApplyRequest.of("20261228NP99"), "idem-dup-409"))
                .isInstanceOf(NaverPayApiException.class)
                .satisfies(ex -> {
                    NaverPayApiException apiEx = (NaverPayApiException) ex;
                    assertThat(apiEx.isIdempotentConflict()).isTrue();
                    assertThat(apiEx.matches(NaverPayErrorCode.ALREADY_ON_GOING)).isTrue();
                });

        assertThatThrownBy(() -> client.applyPayment(
                STORE_AUTH, NaverPayApplyRequest.of("20261228NP99"), null))
                .isInstanceOf(NaverPayTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage()).contains("[MASKED]").doesNotContain(leakedUserId);
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }
}
