package com.nebp.pginterface.v2.provider.tosspayments.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsRestClientConfig;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsTransportException;
import com.nebp.pginterface.v2.provider.tosspayments.model.TossPaymentsBillingTransferInfo;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsBillingDeleteResponse;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsPaymentResponse;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * {@link TossPaymentsBillingClient}와 {@link TossPaymentsRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(TossPaymentsBillingClient.class)
@Import(TossPaymentsRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.tosspayments.base-url=https://api.tosspayments.com"
})
@ExtendWith(OutputCaptureExtension.class)
class TossPaymentsBillingClientTest {

    private static final String TEST_SECRET_KEY = "test_sk_zXLkKEypNArWmo50nX3lmeaxYG5R";
    private static final BasicAuth DEFAULT_AUTH = BasicAuth.of(TEST_SECRET_KEY);
    private static final String EXPECTED_BASIC_AUTH =
            "Basic dGVzdF9za196WExrS0V5cE5BcldtbzUwblgzbG1lYXhZRzVSOg==";

    @Autowired
    private TossPaymentsBillingClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 빌링키 발급 시 선택적 {@code Idempotency-Key} 헤더 지원, 공식 {@code Billing} 객체 스펙
     * ({@code mId}, {@code cardCompany}, {@code cardNumber}, 배열 {@code transfers}) 역직렬화 및
     * 로그·{@code toString()} 마스킹을 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void issueBillingKeySupportsIdempotencyDeserializesBillingTransfersListAndMasksSecrets(CapturedOutput output) {
        String responseJson = """
                {
                  "mId": "tosspayments",
                  "billingKey": "billing_key_secret_value",
                  "customerKey": "CUST-EBP-98765",
                  "method": "계좌이체",
                  "authenticatedAt": "2026-12-10T20:56:00+09:00",
                  "cardCompany": "현대",
                  "cardNumber": "43301234****123*",
                  "transfers": [
                    {
                      "bankName": "우리",
                      "bankCode": "20",
                      "bankAccountNumber": "1002***123456"
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/billing/authorizations/issue"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andExpect(header("Idempotency-Key", "ISSUE-IDEMP-01"))
                .andExpect(jsonPath("$.authKey").value("auth_key_from_callback"))
                .andExpect(jsonPath("$.customerKey").value("CUST-EBP-98765"))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentsBillingIssueRequest issueRequest =
                new TossPaymentsBillingIssueRequest("auth_key_from_callback", "CUST-EBP-98765");
        TossPaymentsBillingIssueResponse response = client.issueBillingKey(
                DEFAULT_AUTH,
                issueRequest,
                "ISSUE-IDEMP-01"
        );

        server.verify();
        assertThat(issueRequest.toString()).doesNotContain("auth_key_from_callback").contains("[MASKED]");
        assertThat(response.mId()).isEqualTo("tosspayments");
        assertThat(response.billingKey()).isEqualTo("billing_key_secret_value");
        assertThat(response.cardCompany()).isEqualTo("현대");
        assertThat(response.cardNumber()).isEqualTo("43301234****123*");
        assertThat(response.transfers()).hasSize(1);
        TossPaymentsBillingTransferInfo transfer = response.transfers().get(0);
        assertThat(transfer.bankName()).isEqualTo("우리");
        assertThat(transfer.bankCode()).isEqualTo("20");
        assertThat(transfer.bankAccountNumber()).isEqualTo("1002***123456");
        assertThatThrownBy(() -> response.transfers().add(transfer))
                .isInstanceOf(UnsupportedOperationException.class);

        assertThat(response.toString())
                .doesNotContain("billing_key_secret_value")
                .doesNotContain("43301234****123*")
                .doesNotContain("1002***123456")
                .contains("[MASKED]");

        String logs = output.getAll();
        assertThat(logs)
                .contains("/v1/billing/authorizations/issue")
                .doesNotContain("auth_key_from_callback")
                .doesNotContain("billing_key_secret_value")
                .doesNotContain("43301234****123*")
                .doesNotContain("1002***123456")
                .doesNotContain(TEST_SECRET_KEY);
    }

    /**
     * 빌링키 과금 API 호출 시 선택 요청 필드({@code customerMobilePhone}, {@code taxFreeAmount},
     * {@code taxExemptionAmount}, {@code cardInstallmentPlan}) 직렬화 및 URI 경로 마스킹을 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void chargeBillingSerializesOptionalFieldsAndMasksBillingKeyInUriPathLogs(CapturedOutput output) {
        String responseJson = """
                {
                  "paymentKey": "tviva20261210BILL01",
                  "type": "BILLING",
                  "orderId": "ORD-20261210-0003",
                  "status": "DONE",
                  "method": "카드",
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
                .andExpect(jsonPath("$.customerMobilePhone").value("01012345678"))
                .andExpect(jsonPath("$.taxFreeAmount").value(0))
                .andExpect(jsonPath("$.taxExemptionAmount").value(0))
                .andExpect(jsonPath("$.cardInstallmentPlan").value(0))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentsPaymentResponse response = client.chargeBilling(
                DEFAULT_AUTH,
                "billing_key_secret_value",
                new TossPaymentsBillingChargeRequest(
                        "CUST-EBP-98765",
                        15000L,
                        "ORD-20261210-0003",
                        "정기 구독 결제",
                        "user@example.com",
                        "홍길동",
                        "01012345678",
                        0L,
                        0L,
                        0
                ),
                "ORD-20261210-0003"
        );

        server.verify();
        assertThat(response.status()).isEqualTo("DONE");
        assertThat(response.type()).isEqualTo("BILLING");

        String logs = output.getAll();
        assertThat(logs)
                .contains("POST https://api.tosspayments.com/v1/billing/[MASKED]")
                .doesNotContain("billing_key_secret_value");
    }

    /**
     * 빌링키 삭제 API({@code DELETE /v1/billing/{billingKey}})가 삭제 응답을 반환하고,
     * URI 경로·응답 본문 로그 및 {@code toString()}에서 평문 빌링키를 마스킹하는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void deleteBillingKeyCallsDeleteEndpointAndMasksBillingKeyInLogsAndToString(CapturedOutput output) {
        String responseJson = """
                {
                  "billingKey": "wm60xF900HXZRzReBluSSgJriVX7d7rS0oyslw4zRwg="
                }
                """;

        server.expect(requestTo("https://api.tosspayments.com/v1/billing/wm60xF900HXZRzReBluSSgJriVX7d7rS0oyslw4zRwg%3D"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header(HttpHeaders.AUTHORIZATION, EXPECTED_BASIC_AUTH))
                .andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

        TossPaymentsBillingDeleteResponse deleted = client.deleteBillingKey(
                DEFAULT_AUTH,
                "wm60xF900HXZRzReBluSSgJriVX7d7rS0oyslw4zRwg="
        );

        server.verify();
        assertThat(deleted.billingKey()).isEqualTo("wm60xF900HXZRzReBluSSgJriVX7d7rS0oyslw4zRwg=");
        assertThat(deleted.toString())
                .isEqualTo("TossPaymentsBillingDeleteResponse[billingKey=[MASKED]]")
                .doesNotContain("wm60xF900HXZRzReBluSSgJriVX7d7rS0oyslw4zRwg");

        String logs = output.getAll();
        assertThat(logs)
                .contains("DELETE https://api.tosspayments.com/v1/billing/[MASKED]")
                .contains("\"billingKey\":\"[MASKED]\"")
                .doesNotContain("wm60xF900HXZRzReBluSSgJriVX7d7rS0oyslw4zRwg");
    }

    /**
     * 빌링키 과금·삭제 요청 중 타임아웃 전송 예외 발생 시
     * {@link TossPaymentsTransportException}({@link ExternalTransportException})으로 변환되고
     * 예외 메시지와 로그 모두 {@code /v1/billing/[MASKED]}로 마스킹되는지 검증합니다.
     *
     * @param output 테스트 실행 중 캡처된 로그 출력
     */
    @Test
    void transportErrorWrapsIntoMaskedTossPaymentsTransportException(CapturedOutput output) {
        server.expect(requestTo("https://api.tosspayments.com/v1/billing/secret_bk_999"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> client.chargeBilling(
                DEFAULT_AUTH,
                "secret_bk_999",
                new TossPaymentsBillingChargeRequest("CUST-1", 10000L, "ORD-TO-1", "정기 결제", null, null),
                "ORD-TO-1"
        ))
                .isInstanceOf(TossPaymentsTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    TossPaymentsTransportException transportEx = (TossPaymentsTransportException) ex;
                    assertThat(transportEx.getOperation()).isEqualTo("chargeBilling");
                    assertThat(transportEx.getMessage())
                            .contains("/v1/billing/[MASKED]")
                            .doesNotContain("secret_bk_999");
                    assertThat(transportEx.getCause()).isInstanceOf(SocketTimeoutException.class);
                });

        server.verify();
        assertThat(output.getAll())
                .contains("TossPayments Transport Error: POST https://api.tosspayments.com/v1/billing/[MASKED]")
                .doesNotContain("secret_bk_999");
    }

    /**
     * 공백 또는 경로 탐색이 포함된 {@code billingKey}를 과금·삭제 호출 전에 즉시 차단하는지 검증합니다.
     */
    @Test
    void billingKeyValidationRejectsBlankOrPathTraversalBeforeHttpCall() {
        assertThatThrownBy(() -> client.chargeBilling(
                DEFAULT_AUTH,
                "   ",
                new TossPaymentsBillingChargeRequest("CUST-1", 1000L, "ORD-1", "상품", null, null),
                "idemp"
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> client.deleteBillingKey(DEFAULT_AUTH, "../bk"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> client.deleteBillingKey(DEFAULT_AUTH, "authorizations/issue"))
                .isInstanceOf(IllegalArgumentException.class);

        server.verify();
    }
}
