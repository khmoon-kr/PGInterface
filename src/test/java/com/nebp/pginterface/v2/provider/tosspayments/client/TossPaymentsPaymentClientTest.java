package com.nebp.pginterface.v2.provider.tosspayments.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsRestClientConfig;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsErrorCode;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsPaymentResponse;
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
 * {@link TossPaymentsPaymentClient}와 {@link TossPaymentsRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(TossPaymentsPaymentClient.class)
@Import(TossPaymentsRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.tosspayments.base-url=https://api.tosspayments.com"
})
@ExtendWith(OutputCaptureExtension.class)
class TossPaymentsPaymentClientTest {

    private static final String TEST_SECRET_KEY = "test_sk_zXLkKEypNArWmo50nX3lmeaxYG5R";
    private static final BasicAuth DEFAULT_AUTH = BasicAuth.of(TEST_SECRET_KEY);
    private static final String EXPECTED_BASIC_AUTH =
            "Basic dGVzdF9za196WExrS0V5cE5BcldtbzUwblgzbG1lYXhZRzVSOg==";

    @Autowired
    private TossPaymentsPaymentClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 승인 요청 시 {@link BasicAuth} 및 {@code Idempotency-Key} 헤더가 전송되고,
     * 공식 {@code Payment} 객체 확장 필드({@code version}, {@code type}, {@code mId}, {@code currency},
     * 세액, {@code card} 매입/무이자 필드, {@code discount}, {@code receipt}, {@code metadata})와
     * 미지 필드 무시 동작을 검증합니다.
     */
    @Test
    void confirmIncludesExactBasicAuthAndDeserializesExtendedPaymentFieldsWithUnknownFields() {
        String responseJson = """
                {
                  "version": "2024-06-01",
                  "paymentKey": "tviva20261210123456ABC",
                  "type": "NORMAL",
                  "orderId": "ORD-20261210-0001",
                  "orderName": "토스 티셔츠 외 1건",
                  "mId": "tosspayments",
                  "currency": "KRW",
                  "status": "DONE",
                  "method": "간편결제",
                  "totalAmount": 15000,
                  "balanceAmount": 15000,
                  "suppliedAmount": 13636,
                  "vat": 1364,
                  "taxFreeAmount": 0,
                  "taxExemptionAmount": 0,
                  "isPartialCancelable": true,
                  "country": "KR",
                  "lastTransactionKey": "tx_confirm_001",
                  "requestedAt": "2026-12-10T20:54:00+09:00",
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
                    "installmentPlanMonths": 3,
                    "isInterestFree": true,
                    "interestPayer": "MERCHANT",
                    "approveNo": "00000000",
                    "useCardPoint": false,
                    "cardType": "신용",
                    "ownerType": "개인",
                    "acquireStatus": "READY",
                    "amount": 5000
                  },
                  "discount": {
                    "amount": 500
                  },
                  "receipt": {
                    "url": "https://dashboard.tosspayments.com/sales-slip?transactionId=abc"
                  },
                  "metadata": {
                    "storeId": "STORE-01"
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

        TossPaymentsPaymentResponse response = client.confirm(
                DEFAULT_AUTH,
                new TossPaymentsConfirmRequest("tviva20261210123456ABC", "ORD-20261210-0001", 15000L),
                "ORD-20261210-0001"
        );

        server.verify();
        assertThat(response.version()).isEqualTo("2024-06-01");
        assertThat(response.type()).isEqualTo("NORMAL");
        assertThat(response.mId()).isEqualTo("tosspayments");
        assertThat(response.currency()).isEqualTo("KRW");
        assertThat(response.suppliedAmount()).isEqualTo(13636L);
        assertThat(response.vat()).isEqualTo(1364L);
        assertThat(response.isPartialCancelable()).isTrue();
        assertThat(response.country()).isEqualTo("KR");
        assertThat(response.lastTransactionKey()).isEqualTo("tx_confirm_001");
        assertThat(response.easyPay().provider()).isEqualTo("토스페이");
        assertThat(response.card().isInterestFree()).isTrue();
        assertThat(response.card().interestPayer()).isEqualTo("MERCHANT");
        assertThat(response.card().useCardPoint()).isFalse();
        assertThat(response.card().acquireStatus()).isEqualTo("READY");
        assertThat(response.discount().amount()).isEqualTo(500L);
        assertThat(response.receipt().url()).contains("sales-slip");
        assertThat(response.metadata()).containsEntry("storeId", "STORE-01");
        assertThatThrownBy(() -> response.metadata().put("k", "v"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * 계좌이체 일반결제 승인 응답의 {@code transfer} 계좌 정보가 올바르게 역직렬화되는지 검증합니다.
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
                  }
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentsPaymentResponse response = client.confirm(
                DEFAULT_AUTH,
                new TossPaymentsConfirmRequest("tviva20261210QUICK01", "ORD-20261210-0002", 25000L),
                "ORD-20261210-0002"
        );

        server.verify();
        assertThat(response.transfer()).isNotNull();
        assertThat(response.transfer().bankCode()).isEqualTo("20");
        assertThat(response.transfer().settlementStatus()).isEqualTo("COMPLETED");
    }

    /**
     * 전액 취소 시 선택 필드가 생략되고, 부분 취소 시 세금·통화·취소요청 ID 직렬화 및
     * {@code cancels} 확장 필드 역직렬화가 정상 동작하는지 검증합니다.
     */
    @Test
    void cancelFullOmitsOptionalFieldsAndPartialIncludesExtendedCancelFields() {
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
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andExpect(header("Idempotency-Key", "CANCEL-REQ-1"))
                .andExpect(jsonPath("$.cancelReason").value("고객 요청 취소"))
                .andExpect(jsonPath("$.cancelAmount").doesNotExist())
                .andExpect(jsonPath("$.taxFreeAmount").doesNotExist())
                .andExpect(jsonPath("$.currency").doesNotExist())
                .andExpect(jsonPath("$.cancelRequestId").doesNotExist())
                .andRespond(withSuccess(fullCancelJson, MediaType.APPLICATION_JSON));

        TossPaymentsPaymentResponse fullResponse = client.cancel(
                DEFAULT_AUTH,
                "tviva20261210123456ABC",
                TossPaymentsCancelRequest.fullCancel("고객 요청 취소"),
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
                      "taxFreeAmount": 500,
                      "taxExemptionAmount": 0,
                      "refundableAmount": 10000,
                      "cardDiscountAmount": 100,
                      "transferDiscountAmount": 0,
                      "easyPayDiscountAmount": 200,
                      "receiptKey": "rcpt_01",
                      "cancelStatus": "DONE",
                      "cancelRequestId": "CREQ-20261210-01"
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/tviva20261210123456ABC/cancel"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andExpect(header("Idempotency-Key", "CANCEL-REQ-2"))
                .andExpect(jsonPath("$.cancelReason").value("부분 환불"))
                .andExpect(jsonPath("$.cancelAmount").value(5000))
                .andExpect(jsonPath("$.taxFreeAmount").value(500))
                .andExpect(jsonPath("$.taxExemptionAmount").value(0))
                .andExpect(jsonPath("$.currency").value("KRW"))
                .andExpect(jsonPath("$.cancelRequestId").value("CREQ-20261210-01"))
                .andRespond(withSuccess(partialCancelJson, MediaType.APPLICATION_JSON));

        TossPaymentsPaymentResponse partialResponse = client.cancel(
                DEFAULT_AUTH,
                "tviva20261210123456ABC",
                new TossPaymentsCancelRequest("부분 환불", 5000L, 500L, 0L, "KRW", "CREQ-20261210-01"),
                "CANCEL-REQ-2"
        );

        server.verify();
        assertThat(partialResponse.status()).isEqualTo("PARTIAL_CANCELED");
        assertThat(partialResponse.cancels()).hasSize(1);
        assertThat(partialResponse.cancels().get(0).taxFreeAmount()).isEqualTo(500L);
        assertThat(partialResponse.cancels().get(0).cardDiscountAmount()).isEqualTo(100L);
        assertThat(partialResponse.cancels().get(0).easyPayDiscountAmount()).isEqualTo(200L);
        assertThat(partialResponse.cancels().get(0).receiptKey()).isEqualTo("rcpt_01");
        assertThat(partialResponse.cancels().get(0).cancelRequestId()).isEqualTo("CREQ-20261210-01");
    }

    /**
     * {@code paymentKey} 기반 단건 조회 API({@code GET /v1/payments/{paymentKey}})가
     * 실패한 거래의 {@code failure} 정보까지 정확히 역직렬화하는지 검증합니다.
     */
    @Test
    void getPaymentByPaymentKeyQueriesCorrectEndpointAndDeserializesFailureInfo() {
        String responseJson = """
                {
                  "paymentKey": "pk_aborted_001",
                  "orderId": "ORD-20261210-9999",
                  "status": "ABORTED",
                  "totalAmount": 15000,
                  "failure": {
                    "code": "COMMON_ERROR",
                    "message": "일시적인 오류가 발생했습니다."
                  }
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/pk_aborted_001"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentsPaymentResponse response = client.getPaymentByPaymentKey(DEFAULT_AUTH, "pk_aborted_001");

        server.verify();
        assertThat(response.paymentKey()).isEqualTo("pk_aborted_001");
        assertThat(response.status()).isEqualTo("ABORTED");
        assertThat(response.failure()).isNotNull();
        assertThat(response.failure().code()).isEqualTo("COMMON_ERROR");
    }

    /**
     * 주문 번호 조회 API({@code GET /v1/payments/orders/{orderId}})가 올바른 엔드포인트를 호출하는지 검증합니다.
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

        TossPaymentsPaymentResponse response = client.getPaymentByOrderId(DEFAULT_AUTH, "ORD-20261210-0001");

        server.verify();
        assertThat(response.orderId()).isEqualTo("ORD-20261210-0001");
        assertThat(response.status()).isEqualTo("DONE");
    }

    /**
     * HTTP 404, 409(멱등 처리 중), 502 오류 응답이 {@link TossPaymentsApiException}과
     * {@link TossPaymentsErrorCode} 매칭으로 정확히 변환되는지 검증합니다.
     */
    @Test
    void errorResponse404And409And502ParseIntoTossPaymentsApiException() {
        String error409 = """
                {
                  "code": "IDEMPOTENT_REQUEST_PROCESSING",
                  "message": "이전 멱등 요청이 처리중입니다."
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(error409));

        assertThatThrownBy(() -> client.confirm(
                DEFAULT_AUTH,
                new TossPaymentsConfirmRequest("pk", "ord", 1000L),
                "ord"
        ))
                .isInstanceOf(TossPaymentsApiException.class)
                .satisfies(ex -> {
                    TossPaymentsApiException apiEx = (TossPaymentsApiException) ex;
                    assertThat(apiEx.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.matches(TossPaymentsErrorCode.IDEMPOTENT_REQUEST_PROCESSING)).isTrue();
                });

        server.verify();
        server.reset();

        String error404 = """
                {
                  "code": "NOT_FOUND_PAYMENT",
                  "message": "존재하지 않는 결제 정보 입니다."
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/pk_missing"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(error404));

        assertThatThrownBy(() -> client.getPaymentByPaymentKey(DEFAULT_AUTH, "pk_missing"))
                .isInstanceOf(TossPaymentsApiException.class)
                .satisfies(ex -> {
                    TossPaymentsApiException apiEx = (TossPaymentsApiException) ex;
                    assertThat(apiEx.matches(TossPaymentsErrorCode.NOT_FOUND_PAYMENT)).isTrue();
                    assertThat(TossPaymentsErrorCode.fromCode(apiEx.getErrorCode()))
                            .contains(TossPaymentsErrorCode.NOT_FOUND_PAYMENT);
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
                DEFAULT_AUTH,
                new TossPaymentsConfirmRequest("pk", "ord", 1000L),
                "ord"
        ))
                .isInstanceOf(TossPaymentsApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    TossPaymentsApiException apiEx = (TossPaymentsApiException) ex;
                    assertThat(apiEx.is5xxServerError()).isTrue();
                    assertThat(apiEx.matches(TossPaymentsErrorCode.PROVIDER_ERROR)).isTrue();
                });

        server.verify();
    }

    /**
     * 공백 또는 경로 탐색({@code ..}, {@code /})이 포함된 경로 변수를 HTTP 호출 이전에 즉시 차단하는지 검증합니다.
     */
    @Test
    void pathSegmentValidationRejectsBlankOrPathTraversalBeforeHttpCall() {
        assertThatThrownBy(() -> client.getPaymentByPaymentKey(DEFAULT_AUTH, "../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.getPaymentByPaymentKey(DEFAULT_AUTH, "orders/ORD-1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.getPaymentByOrderId(DEFAULT_AUTH, "../orders"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.cancel(
                DEFAULT_AUTH,
                "pk/../../x",
                TossPaymentsCancelRequest.fullCancel("reason"),
                "idemp"
        )).isInstanceOf(IllegalArgumentException.class);

        server.verify();
    }

    /**
     * 멀티 스토어 연속 요청에서 각 스토어의 {@link BasicAuth} 헤더가 격리 전송되고 로그에 평문 키가 남지 않는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void multiStoreSequentialRequestsUsePerStoreAuthorizationHeadersAndMaskLogs(CapturedOutput output) {
        String storeASecret = "store_a_sk_111";
        String storeBSecret = "store_b_sk_222";
        String storeAEncoded = Base64.getEncoder().encodeToString((storeASecret + ":").getBytes(StandardCharsets.UTF_8));
        String storeBEncoded = Base64.getEncoder().encodeToString((storeBSecret + ":").getBytes(StandardCharsets.UTF_8));

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Basic " + storeAEncoded))
                .andRespond(withSuccess("{\"paymentKey\":\"pk_a\",\"orderId\":\"ORD-A\",\"status\":\"DONE\"}",
                        MediaType.APPLICATION_JSON));

        TossPaymentsPaymentResponse responseA = client.confirm(
                BasicAuth.of(storeASecret),
                new TossPaymentsConfirmRequest("pk_a", "ORD-A", 10000L),
                "ORD-A"
        );
        server.verify();
        assertThat(responseA.orderId()).isEqualTo("ORD-A");

        server.reset();

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Basic " + storeBEncoded))
                .andRespond(withSuccess("{\"paymentKey\":\"pk_b\",\"orderId\":\"ORD-B\",\"status\":\"DONE\"}",
                        MediaType.APPLICATION_JSON));

        TossPaymentsPaymentResponse responseB = client.confirm(
                BasicAuth.of(storeBSecret),
                new TossPaymentsConfirmRequest("pk_b", "ORD-B", 20000L),
                "ORD-B"
        );
        server.verify();
        assertThat(responseB.orderId()).isEqualTo("ORD-B");

        String logs = output.getAll();
        assertThat(logs)
                .contains("Authorization=[Basic [MASKED]]")
                .doesNotContain(storeASecret)
                .doesNotContain(storeBSecret)
                .doesNotContain(storeAEncoded)
                .doesNotContain(storeBEncoded);
    }

    /**
     * {@code null} 인증 정보 또는 잘못된 시크릿 키가 HTTP 호출 전에 즉시 차단되는지 검증합니다.
     */
    @Test
    void invalidOrNullCredentialsRejectedBeforeHttpCall() {
        assertThatThrownBy(() -> client.confirm(
                null,
                new TossPaymentsConfirmRequest("pk", "ord", 1000L),
                "ord"
        )).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> BasicAuth.of("sk_invalid:colon"))
                .isInstanceOf(IllegalArgumentException.class);
        server.verify();
    }
}
