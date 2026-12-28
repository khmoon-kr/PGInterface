package com.nebp.pginterface.v2.provider.naverpay.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayAuth;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayRestClientConfig;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayApiException;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayErrorCode;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayTransportException;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentExpireRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentListRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayApplyResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentExpireResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentListResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentPayReserveResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentRegistResponse;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * {@link NaverPayRecurrentClient}의 자동·정기결제 6종 API(등록예약, 등록완료, 등록해지, 등록조회,
 * 과금예약 v3, 과금승인 v3), Live/Sandbox 동적 전환 및 {@code recurrentId}·{@code tempReceiptId}
 * Zero-Leak 마스킹을 {@code @RestClientTest}로 검증하는 슬라이스 테스트입니다.
 */
@RestClientTest(NaverPayRecurrentClient.class)
@Import(NaverPayRestClientConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class NaverPayRecurrentClientTest {

    private static final String RECURRENT_SECRET = "npay_recurrent_secret_554433";
    private static final HttpAuth RECURRENT_AUTH =
            NaverPayAuth.of("npay_recurrent_cid", RECURRENT_SECRET, "chain_recurrent_01");

    @Autowired
    private NaverPayRecurrentClient client;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void executesFullRecurrentLifecycleAndMasksRecurrentSecretsInLogsAndToString(CapturedOutput output) {
        String rawTempReceipt = "TEMP_RCPT_SECRET_20261228";
        String rawRecurrentId = "20261228RE9988776655";
        String rawEmail = "subscriber@example.com";

        NaverPayRecurrentClient sandboxClient = client.forEnvironment(EndpointEnvironment.SANDBOX);

        // 1. reserveRegistration
        server.expect(requestTo("https://dev-pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/regist/v1/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Naver-Client-Secret", RECURRENT_SECRET))
                .andExpect(content().string(containsString("productCode=SUB-PLAN-PRO")))
                .andRespond(withSuccess("""
                        {"code":"Success","message":"성공","body":{"reserveId":"REG_RES_01"}}
                        """, MediaType.APPLICATION_JSON));

        // 2. approveRegistration
        server.expect(requestTo("https://dev-pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/regist/v1/approval"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string("reserveId=REG_RES_01&tempReceiptId=" + rawTempReceipt))
                .andRespond(withSuccess("""
                        {
                          "code": "Success",
                          "message": "성공",
                          "body": {
                            "reserveId": "REG_RES_01",
                            "tempReceiptId": "%s",
                            "recurrentId": "%s",
                            "userEmail": "%s",
                            "userIdentifier": "encUserHash99="
                          }
                        }
                        """.formatted(rawTempReceipt, rawRecurrentId, rawEmail), MediaType.APPLICATION_JSON));

        // 3. listRegistrations (JSON)
        server.expect(requestTo("https://dev-pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/v1/list"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.recurrentId").value(rawRecurrentId))
                .andRespond(withSuccess("""
                        {
                          "code": "Success",
                          "message": "성공",
                          "body": {
                            "list": [{
                              "recurrentId": "%s",
                              "productCode": "SUB-PLAN-PRO",
                              "naverPointUse": "Y",
                              "primaryPayMeans": "CARD",
                              "primaryPayMeansCorpCd": "C0",
                              "primaryPayMeansNo": "4658-****-****-9999",
                              "recurrentState": "VALID",
                              "registYmdt": "20261228100000"
                            }],
                            "totalCount": 1,
                            "responseCount": 1,
                            "totalPageCount": 1,
                            "currentPageNumber": 1
                          }
                        }
                        """.formatted(rawRecurrentId), MediaType.APPLICATION_JSON));

        // 4. reserveRecurrentPayment (v3)
        server.expect(requestTo("https://dev-pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/pay/v3/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("recurrentId=" + rawRecurrentId)))
                .andRespond(withSuccess("""
                        {"code":"Success","message":"성공","body":{"recurrentId":"%s","paymentId":"20261228NP_REC_01"}}
                        """.formatted(rawRecurrentId), MediaType.APPLICATION_JSON));

        // 5. approveRecurrentPayment (v3)
        server.expect(requestTo("https://dev-pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/pay/v3/approval"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string("paymentId=20261228NP_REC_01"))
                .andRespond(withSuccess("""
                        {
                          "code": "Success",
                          "message": "성공",
                          "body": {
                            "recurrentId": "%s",
                            "paymentId": "20261228NP_REC_01",
                            "detail": {
                              "paymentId": "20261228NP_REC_01",
                              "payHistId": "20261228NP_REC_H01",
                              "admissionState": "SUCCESS",
                              "totalPayAmount": 9900
                            }
                          }
                        }
                        """.formatted(rawRecurrentId), MediaType.APPLICATION_JSON));

        // 6. expireRegistration
        server.expect(requestTo("https://dev-pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/expire/v1/request"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("recurrentId=" + rawRecurrentId)))
                .andRespond(withSuccess("""
                        {"code":"Success","message":"성공","body":{"recurrentId":"%s"}}
                        """.formatted(rawRecurrentId), MediaType.APPLICATION_JSON));

        NaverPayRecurrentRegistResponse regRes = sandboxClient.reserveRegistration(
                RECURRENT_AUTH,
                new NaverPayRecurrentRegistReserveRequest(
                        "SUB-PLAN-PRO", "월간 멤버십", 1, 9900L,
                        "https://pay.example.com/npay/recurrent-return", "USER-HASH-01",
                        null, null, null, null),
                "idem-reg-res-01"
        );
        assertThat(regRes.body().reserveId()).isEqualTo("REG_RES_01");

        NaverPayRecurrentRegistApprovalRequest regApproveReq =
                new NaverPayRecurrentRegistApprovalRequest("REG_RES_01", rawTempReceipt);
        NaverPayRecurrentRegistResponse approvedReg =
                sandboxClient.approveRegistration(RECURRENT_AUTH, regApproveReq, "idem-reg-app-01");
        assertThat(approvedReg.body().recurrentId()).isEqualTo(rawRecurrentId);

        NaverPayRecurrentListRequest listReq = NaverPayRecurrentListRequest.ofRecurrentId(rawRecurrentId);
        NaverPayRecurrentListResponse listRes = sandboxClient.listRegistrations(RECURRENT_AUTH, listReq);
        assertThat(listRes.body().list()).hasSize(1);
        assertThat(listRes.body().list().get(0).recurrentState()).isEqualTo("VALID");

        NaverPayRecurrentPayReserveRequest payResReq = new NaverPayRecurrentPayReserveRequest(
                rawRecurrentId, 9900L, 9900L, 0L, "월간 멤버십 1회차", 1,
                "ORD-REC-01", null, "USER-HASH-01", null, null,
                null, null, null, null, null, null, null
        );
        NaverPayRecurrentPayReserveResponse payRes =
                sandboxClient.reserveRecurrentPayment(RECURRENT_AUTH, payResReq, "idem-rec-pay-res-01");
        assertThat(payRes.body().paymentId()).isEqualTo("20261228NP_REC_01");

        NaverPayApplyResponse payApproved = sandboxClient.approveRecurrentPayment(
                RECURRENT_AUTH, NaverPayRecurrentPayApprovalRequest.of("20261228NP_REC_01"), "idem-rec-pay-app-01");
        assertThat(payApproved.body().detail().totalPayAmount()).isEqualTo(9900L);

        NaverPayRecurrentExpireRequest expireReq =
                new NaverPayRecurrentExpireRequest(rawRecurrentId, "1", "구독 해지");
        NaverPayRecurrentExpireResponse expired =
                sandboxClient.expireRegistration(RECURRENT_AUTH, expireReq, "idem-rec-exp-01");
        assertThat(expired.body().recurrentId()).isEqualTo(rawRecurrentId);

        // Zero-Leak assertions on DTO toString() and HTTP logs
        assertThat(regApproveReq.toString()).doesNotContain(rawTempReceipt);
        assertThat(approvedReg.toString()).doesNotContain(rawRecurrentId).doesNotContain(rawTempReceipt).doesNotContain(rawEmail);
        assertThat(listReq.toString()).doesNotContain(rawRecurrentId);
        assertThat(listRes.toString()).doesNotContain(rawRecurrentId).doesNotContain("4658-****-****-9999");
        assertThat(payResReq.toString()).doesNotContain(rawRecurrentId);
        assertThat(payRes.toString()).doesNotContain(rawRecurrentId);
        assertThat(payApproved.toString()).doesNotContain(rawRecurrentId);
        assertThat(expireReq.toString()).doesNotContain(rawRecurrentId);
        assertThat(expired.toString()).doesNotContain(rawRecurrentId);
        assertThat(output.getAll())
                .doesNotContain(RECURRENT_SECRET)
                .doesNotContain(rawRecurrentId)
                .doesNotContain(rawTempReceipt)
                .doesNotContain(rawEmail);

        server.verify();
    }

    @Test
    void mapsBankCheckTimeAndMasksRecurrentIdOnTransportFailure() {
        String secretRecurrentId = "20261228RE_SECRET_999";

        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/pay/v3/approval"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"code":"BankCheckTime","message":"은행 정기점검 시간(23:45~00:10)입니다."}
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://pay.paygate.naver.com/naverpay-partner/naverpay/payments/recurrent/expire/v1/request"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException("Timeout sending recurrentId=" + secretRecurrentId);
                });

        assertThatThrownBy(() -> client.approveRecurrentPayment(
                RECURRENT_AUTH, NaverPayRecurrentPayApprovalRequest.of("20261228NP_01"), null))
                .isInstanceOf(NaverPayApiException.class)
                .satisfies(ex -> {
                    NaverPayApiException apiEx = (NaverPayApiException) ex;
                    assertThat(apiEx.matches(NaverPayErrorCode.BANK_CHECK_TIME)).isTrue();
                    assertThat(apiEx.isBusinessReplyError()).isTrue();
                });

        assertThatThrownBy(() -> client.expireRegistration(
                RECURRENT_AUTH, new NaverPayRecurrentExpireRequest(secretRecurrentId, "2", "해지"), null))
                .isInstanceOf(NaverPayTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("recurrentId=[MASKED]")
                            .doesNotContain(secretRecurrentId);
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }
}
