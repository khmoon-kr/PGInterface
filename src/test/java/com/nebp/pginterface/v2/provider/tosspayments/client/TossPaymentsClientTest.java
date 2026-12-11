package com.nebp.pginterface.v2.provider.tosspayments.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsRestClientConfig;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentResponse;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossApiException;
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
 * {@link TossPaymentsClient}와 {@link TossPaymentsRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(TossPaymentsClient.class)
@Import(TossPaymentsRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.tosspayments.secret-key=test_sk_zXLkKEypNArWmo50nX3lmeaxYG5R",
        "nebp.pg.v2.tosspayments.base-url=https://api.tosspayments.com"
})
@ExtendWith(OutputCaptureExtension.class)
class TossPaymentsClientTest {

    private static final String EXPECTED_BASIC_AUTH =
            "Basic dGVzdF9za196WExrS0V5cE5BcldtbzUwblgzbG1lYXhZRzVSOg==";

    @Autowired
    private TossPaymentsClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 토스페이 승인 요청 시 Basic Auth·{@code Idempotency-Key} 헤더가 전송되고,
     * 알 수 없는 필드를 무시한 채 복합 응답({@code easyPay} + {@code card})을 역직렬화하는지 검증합니다.
     */
    @Test
    void confirmTossPayIncludesExactBasicAuthAndDeserializesCompositeResponseWithUnknownFields() {
        String responseJson = """
                {
                  "paymentKey": "tviva20261210123456ABC",
                  "orderId": "ORD-20261210-0001",
                  "status": "DONE",
                  "method": "간편결제",
                  "totalAmount": 15000,
                  "balanceAmount": 15000,
                  "approvedAt": "2026-12-10T20:55:00+09:00",
                  "easyPay": {
                    "provider": "토스페이",
                    "amount": 10000,
                    "discountAmount": 0
                  },
                  "card": {
                    "issuerCode": "11",
                    "acquirerCode": "11",
                    "number": "123456******1234",
                    "installmentPlanMonths": 0,
                    "approveNo": "00000000",
                    "cardType": "신용",
                    "ownerType": "개인",
                    "amount": 5000
                  },
                  "newPgField": "ignored"
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andExpect(header("Idempotency-Key", "ORD-20261210-0001"))
                .andExpect(jsonPath("$.paymentKey").value("tviva20261210123456ABC"))
                .andExpect(jsonPath("$.orderId").value("ORD-20261210-0001"))
                .andExpect(jsonPath("$.amount").value(15000))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentResponse response = client.confirm(
                new TossConfirmRequest("tviva20261210123456ABC", "ORD-20261210-0001", 15000L),
                "ORD-20261210-0001"
        );

        server.verify();
        assertThat(response.paymentKey()).isEqualTo("tviva20261210123456ABC");
        assertThat(response.status()).isEqualTo("DONE");
        assertThat(response.easyPay()).isNotNull();
        assertThat(response.easyPay().provider()).isEqualTo("토스페이");
        assertThat(response.easyPay().amount()).isEqualTo(10000L);
        assertThat(response.card()).isNotNull();
        assertThat(response.card().amount()).isEqualTo(5000L);
    }

    /**
     * 빠른계좌이체 일반결제 승인 응답의 {@code transfer} 계좌 정보가 올바르게 역직렬화되는지 검증합니다.
     */
    @Test
    void confirmQuickTransferDeserializesTransferInfo() {
        String responseJson = """
                {
                  "paymentKey": "tviva20261210QUICK01",
                  "orderId": "ORD-20261210-0002",
                  "status": "DONE",
                  "method": "계좌이체",
                  "totalAmount": 25000,
                  "balanceAmount": 25000,
                  "approvedAt": "2026-12-10T20:55:10+09:00",
                  "transfer": {
                    "bankCode": "20",
                    "settlementStatus": "COMPLETED"
                  },
                  "card": null
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentResponse response = client.confirm(
                new TossConfirmRequest("tviva20261210QUICK01", "ORD-20261210-0002", 25000L),
                "ORD-20261210-0002"
        );

        server.verify();
        assertThat(response.transfer()).isNotNull();
        assertThat(response.transfer().bankCode()).isEqualTo("20");
        assertThat(response.transfer().settlementStatus()).isEqualTo("COMPLETED");
        assertThat(response.card()).isNull();
    }

    /**
     * 빌링키 발급 시 로그 및 {@code toString()} 출력에서 시크릿 키와 빌링키가 평문 노출되지 않으며
     * {@code /v1/billing/authorizations/issue} 경로는 유지되는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void issueBillingKeyMasksBillingKeyAndSecretKeyInLogsAndToString(CapturedOutput output) {
        String responseJson = """
                {
                  "billingKey": "billing_key_secret_value",
                  "customerKey": "CUST-EBP-98765",
                  "method": "계좌이체",
                  "authenticatedAt": "2026-12-10T20:56:00+09:00",
                  "transfer": {
                    "bankCode": "20"
                  }
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/billing/authorizations/issue"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andExpect(jsonPath("$.authKey").value("auth_key_from_callback"))
                .andExpect(jsonPath("$.customerKey").value("CUST-EBP-98765"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossBillingIssueResponse response = client.issueBillingKey(
                new TossBillingIssueRequest("auth_key_from_callback", "CUST-EBP-98765")
        );

        server.verify();
        assertThat(response.billingKey()).isEqualTo("billing_key_secret_value");
        assertThat(response.toString()).doesNotContain("billing_key_secret_value");
        assertThat(response.toString()).contains("[MASKED]");

        String logs = output.getAll();
        assertThat(logs).doesNotContain("billing_key_secret_value");
        assertThat(logs).doesNotContain("test_sk_zXLkKEypNArWmo50nX3lmeaxYG5R");
        assertThat(logs).doesNotContain("dGVzdF9za196WExrS0V5cE5BcldtbzUwblgzbG1lYXhZRzVSOg==");
        assertThat(logs).contains("/v1/billing/authorizations/issue");
    }

    /**
     * 빌링키 과금 API 로깅 시 URI 경로의 빌링키 세그먼트가 {@code [MASKED]}로 치환되는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void chargeBillingMasksBillingKeyInUriPathLogs(CapturedOutput output) {
        String responseJson = """
                {
                  "paymentKey": "tviva20261210BILL01",
                  "orderId": "ORD-20261210-0003",
                  "status": "DONE",
                  "method": "계좌이체",
                  "totalAmount": 15000,
                  "balanceAmount": 15000,
                  "approvedAt": "2026-12-10T20:57:00+09:00"
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/billing/billing_key_secret_value"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andExpect(header("Idempotency-Key", "ORD-20261210-0003"))
                .andExpect(jsonPath("$.customerKey").value("CUST-EBP-98765"))
                .andExpect(jsonPath("$.amount").value(15000))
                .andExpect(jsonPath("$.orderId").value("ORD-20261210-0003"))
                .andExpect(jsonPath("$.orderName").value("정기 구독 결제"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentResponse response = client.chargeBilling(
                "billing_key_secret_value",
                new TossBillingChargeRequest(
                        "CUST-EBP-98765",
                        15000L,
                        "ORD-20261210-0003",
                        "정기 구독 결제",
                        "user@example.com",
                        "홍길동"
                ),
                "ORD-20261210-0003"
        );

        server.verify();
        assertThat(response.status()).isEqualTo("DONE");

        String logs = output.getAll();
        assertThat(logs).doesNotContain("billing_key_secret_value");
        assertThat(logs).contains("https://api.tosspayments.com/v1/billing/[MASKED]");
    }

    /**
     * 전액 취소 시 {@code cancelAmount} JSON 필드가 생략되고 부분 취소 시 금액 및 {@code cancels} 목록이
     * 정상 직렬화·역직렬화되는지 검증합니다.
     */
    @Test
    void cancelFullOmitsCancelAmountAndPartialIncludesCancelsList() {
        String fullCancelJson = """
                {
                  "paymentKey": "tviva20261210123456ABC",
                  "orderId": "ORD-20261210-0001",
                  "status": "CANCELED",
                  "totalAmount": 15000,
                  "balanceAmount": 0,
                  "cancels": [
                    {
                      "transactionKey": "tx_full_01",
                      "cancelReason": "고객 요청 취소",
                      "cancelAmount": 15000,
                      "canceledAt": "2026-12-10T21:00:00+09:00",
                      "refundableAmount": 0,
                      "cancelStatus": "DONE"
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/tviva20261210123456ABC/cancel"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "CANCEL-REQ-1"))
                .andExpect(jsonPath("$.cancelReason").value("고객 요청 취소"))
                .andExpect(jsonPath("$.cancelAmount").doesNotExist())
                .andRespond(withSuccess(fullCancelJson, MediaType.APPLICATION_JSON));

        TossPaymentResponse fullResponse = client.cancel(
                "tviva20261210123456ABC",
                TossCancelRequest.fullCancel("고객 요청 취소"),
                "CANCEL-REQ-1"
        );

        server.verify();
        assertThat(fullResponse.status()).isEqualTo("CANCELED");
        assertThat(fullResponse.balanceAmount()).isZero();

        server.reset();

        String partialCancelJson = """
                {
                  "paymentKey": "tviva20261210123456ABC",
                  "orderId": "ORD-20261210-0001",
                  "status": "PARTIAL_CANCELED",
                  "totalAmount": 15000,
                  "balanceAmount": 10000,
                  "cancels": [
                    {
                      "transactionKey": "tx_part_01",
                      "cancelReason": "부분 환불",
                      "cancelAmount": 5000,
                      "canceledAt": "2026-12-10T21:05:00+09:00",
                      "refundableAmount": 10000,
                      "cancelStatus": "DONE"
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/tviva20261210123456ABC/cancel"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "CANCEL-REQ-2"))
                .andExpect(jsonPath("$.cancelReason").value("부분 환불"))
                .andExpect(jsonPath("$.cancelAmount").value(5000))
                .andRespond(withSuccess(partialCancelJson, MediaType.APPLICATION_JSON));

        TossPaymentResponse partialResponse = client.cancel(
                "tviva20261210123456ABC",
                TossCancelRequest.partialCancel("부분 환불", 5000L),
                "CANCEL-REQ-2"
        );

        server.verify();
        assertThat(partialResponse.status()).isEqualTo("PARTIAL_CANCELED");
        assertThat(partialResponse.balanceAmount()).isEqualTo(10000L);
        assertThat(partialResponse.cancels()).hasSize(1);
        assertThat(partialResponse.cancels().get(0).cancelAmount()).isEqualTo(5000L);
    }

    /**
     * 주문 번호 조회 API가 올바른 엔드포인트로 GET 요청을 전송하고 응답을 반환하는지 검증합니다.
     */
    @Test
    void getPaymentByOrderIdQueriesCorrectEndpoint() {
        String responseJson = """
                {
                  "paymentKey": "tviva20261210123456ABC",
                  "orderId": "ORD-20261210-0001",
                  "status": "DONE",
                  "totalAmount": 15000,
                  "balanceAmount": 15000
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/orders/ORD-20261210-0001"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentResponse response = client.getPaymentByOrderId("ORD-20261210-0001");

        server.verify();
        assertThat(response.orderId()).isEqualTo("ORD-20261210-0001");
        assertThat(response.status()).isEqualTo("DONE");
    }

    /**
     * HTTP 4xx 및 5xx 오류 응답 본문이 {@link TossApiException}의 상태·에러코드·메시지로
     * 정확히 변환되는지 검증합니다.
     */
    @Test
    void errorResponse4xxAnd5xxParseIntoTossApiException() {
        String error400 = """
                {
                  "code": "INVALID_REQUEST",
                  "message": "잘못된 요청입니다."
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(error400));

        assertThatThrownBy(() -> client.confirm(
                new TossConfirmRequest("pk", "ord", 1000L),
                "ord"
        ))
                .isInstanceOf(TossApiException.class)
                .satisfies(ex -> {
                    TossApiException apiEx = (TossApiException) ex;
                    assertThat(apiEx.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.is5xxServerError()).isFalse();
                    assertThat(apiEx.getErrorCode()).isEqualTo("INVALID_REQUEST");
                    assertThat(apiEx.getErrorMessage()).isEqualTo("잘못된 요청입니다.");
                });

        server.verify();
        server.reset();

        String error502 = """
                {
                  "code": "PROVIDER_ERROR",
                  "message": "일시적인 오류가 발생했습니다."
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(error502));

        assertThatThrownBy(() -> client.confirm(
                new TossConfirmRequest("pk", "ord", 1000L),
                "ord"
        ))
                .isInstanceOf(TossApiException.class)
                .satisfies(ex -> {
                    TossApiException apiEx = (TossApiException) ex;
                    assertThat(apiEx.getHttpStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(apiEx.is5xxServerError()).isTrue();
                    assertThat(apiEx.getErrorCode()).isEqualTo("PROVIDER_ERROR");
                    assertThat(apiEx.getErrorMessage()).isEqualTo("일시적인 오류가 발생했습니다.");
                });

        server.verify();
    }

    /**
     * 공백 또는 경로 탐색({@code ..}, {@code /})이 포함된 경로 변수를 HTTP 호출 이전에
     * 즉시 차단하는지 검증합니다.
     */
    @Test
    void pathSegmentValidationRejectsBlankOrPathTraversalBeforeHttpCall() {
        assertThatThrownBy(() -> client.getPaymentByOrderId("../orders"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> client.cancel(
                "pk/../../x",
                TossCancelRequest.fullCancel("reason"),
                "idemp"
        ))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> client.chargeBilling(
                "   ",
                new TossBillingChargeRequest("CUST-1", 1000L, "ORD-1", "상품", null, null),
                "idemp"
        ))
                .isInstanceOf(IllegalArgumentException.class);

        server.verify();
    }
}
