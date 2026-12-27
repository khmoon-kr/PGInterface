package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgRestClientConfig;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgErrorCode;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelOrRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCaptureRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgOrderInquiryRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgModificationResponse;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgPaymentResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * {@link WorldpayWpgModificationClient}의 주문 변경({@code capture}, {@code cancel}, {@code refund},
 * {@code cancelOrRefund}) 및 주문 상태 조회({@code inquireOrder}) XML 계약을 검증하는 슬라이스 테스트입니다.
 */
@RestClientTest(WorldpayWpgModificationClient.class)
@Import(WorldpayWpgRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.worldpaywpg.base-url=https://secure.worldpay.com"
})
class WorldpayWpgModificationClientTest {

    private static final String ENDPOINT = "https://secure.worldpay.com/jsp/merchant/xml/paymentService.jsp";
    private static final MediaType TEXT_XML_UTF8 = new MediaType("text", "xml", StandardCharsets.UTF_8);
    private static final BasicAuth AUTH = BasicAuth.of("wpg_mod_user", "wpg_mod_pass");

    @Autowired
    private WorldpayWpgModificationClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * {@code capture}, {@code cancel}, {@code refund}, {@code cancelOrRefund}가 공식 WPG
     * {@code <modify><orderModification>} XML로 직렬화되고 {@code <reply><ok>} 응답을 파싱하는지 검증합니다.
     */
    @Test
    void modificationsSerializeValidXmlAndParseReceivedReplies() {
        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasic()))
                .andExpect(content().string(containsString(
                        "<capture reference=\"CAP-01\" sequenceNumber=\"1\" totalCount=\"2\">")))
                .andExpect(content().string(containsString("debitCreditIndicator=\"credit\"")))
                .andRespond(withSuccess("""
                        <?xml version="1.0" encoding="UTF-8"?>
                        <paymentService version="1.4" merchantCode="MERCHANT_01">
                          <reply>
                            <ok>
                              <captureReceived orderCode="ORD-MOD-01">
                                <amount value="2500" currencyCode="EUR" exponent="2" debitCreditIndicator="credit"/>
                              </captureReceived>
                            </ok>
                          </reply>
                        </paymentService>
                        """, TEXT_XML_UTF8));

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("<orderModification orderCode=\"ORD-MOD-01\"><cancel/>")))
                .andRespond(withSuccess("""
                        <?xml version="1.0" encoding="UTF-8"?>
                        <paymentService version="1.4" merchantCode="MERCHANT_01">
                          <reply><ok><cancelReceived orderCode="ORD-MOD-01"/></ok></reply>
                        </paymentService>
                        """, TEXT_XML_UTF8));

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("<refund reference=\"REF-01\" fastRefund=\"true\">")))
                .andRespond(withSuccess("""
                        <?xml version="1.0" encoding="UTF-8"?>
                        <paymentService version="1.4" merchantCode="MERCHANT_01">
                          <reply>
                            <ok>
                              <refundReceived orderCode="ORD-MOD-01">
                                <amount value="1200" currencyCode="EUR" exponent="2" debitCreditIndicator="credit"/>
                              </refundReceived>
                            </ok>
                          </reply>
                        </paymentService>
                        """, TEXT_XML_UTF8));

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("<orderModification orderCode=\"ORD-MOD-01\"><cancelOrRefund/>")))
                .andRespond(withSuccess("""
                        <?xml version="1.0" encoding="UTF-8"?>
                        <paymentService version="1.4" merchantCode="MERCHANT_01">
                          <reply><ok><voidReceived orderCode="ORD-MOD-01"/></ok></reply>
                        </paymentService>
                        """, TEXT_XML_UTF8));

        WorldpayWpgModificationResponse captured = client.capture(
                AUTH,
                new WorldpayWpgCaptureRequest(
                        "MERCHANT_01", "ORD-MOD-01",
                        WorldpayWpgAmountInfo.credit("EUR", 2, 2500L),
                        "CAP-01", 1, 2)
        );
        assertThat(captured.receivedType()).isEqualTo("captureReceived");
        assertThat(captured.amount().value()).isEqualTo(2500L);

        WorldpayWpgModificationResponse canceled = client.cancel(
                AUTH,
                WorldpayWpgCancelRequest.full("MERCHANT_01", "ORD-MOD-01")
        );
        assertThat(canceled.receivedType()).isEqualTo("cancelReceived");

        WorldpayWpgModificationResponse refunded = client.refund(
                AUTH,
                new WorldpayWpgRefundRequest(
                        "MERCHANT_01", "ORD-MOD-01",
                        WorldpayWpgAmountInfo.credit("EUR", 2, 1200L),
                        "REF-01", true)
        );
        assertThat(refunded.receivedType()).isEqualTo("refundReceived");
        assertThat(refunded.amount().value()).isEqualTo(1200L);

        WorldpayWpgModificationResponse voided = client.cancelOrRefund(
                AUTH,
                WorldpayWpgCancelOrRefundRequest.full("MERCHANT_01", "ORD-MOD-01")
        );
        assertThat(voided.receivedType()).isEqualTo("voidReceived");
        server.verify();
    }

    /**
     * {@code inquireOrder}가 주문 상태를 정상 조회하고, 미존재 주문에 대한 {@code <reply><error code="5">} 및
     * HTTP {@code 401} 인증 오류를 {@link WorldpayWpgApiException}으로 변환하는지 검증합니다.
     */
    @Test
    void inquireOrderParsesStatusAndMapsXmlAndHttpErrors() {
        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("<inquiry><orderInquiry orderCode=\"ORD-INQ-01\"/></inquiry>")))
                .andRespond(withSuccess("""
                        <?xml version="1.0" encoding="UTF-8"?>
                        <paymentService version="1.4" merchantCode="MERCHANT_01">
                          <reply>
                            <orderStatus orderCode="ORD-INQ-01">
                              <payment>
                                <paymentMethod>ECMC-SSL</paymentMethod>
                                <amount value="9900" currencyCode="GBP" exponent="2"/>
                                <lastEvent>CAPTURED</lastEvent>
                              </payment>
                            </orderStatus>
                          </reply>
                        </paymentService>
                        """, TEXT_XML_UTF8));

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        <?xml version="1.0" encoding="UTF-8"?>
                        <paymentService version="1.4" merchantCode="MERCHANT_01">
                          <reply>
                            <error code="5"><![CDATA[Could not find payment for order]]></error>
                          </reply>
                        </paymentService>
                        """, TEXT_XML_UTF8));

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(TEXT_XML_UTF8)
                        .body("""
                                <?xml version="1.0" encoding="UTF-8"?>
                                <paymentService version="1.4" merchantCode="MERCHANT_01">
                                  <reply><error code="401">Authentication failed</error></reply>
                                </paymentService>
                                """));

        WorldpayWpgPaymentResponse status = client.inquireOrder(
                AUTH,
                new WorldpayWpgOrderInquiryRequest("MERCHANT_01", "ORD-INQ-01")
        );
        assertThat(status.lastEvent()).isEqualTo("CAPTURED");
        assertThat(status.payment().amount().value()).isEqualTo(9900L);

        assertThatThrownBy(() -> client.inquireOrder(
                AUTH, new WorldpayWpgOrderInquiryRequest("MERCHANT_01", "ORD-MISSING")))
                .isInstanceOf(WorldpayWpgApiException.class)
                .satisfies(ex -> {
                    WorldpayWpgApiException apiEx = (WorldpayWpgApiException) ex;
                    assertThat(apiEx.isXmlReplyError()).isTrue();
                    assertThat(apiEx.matches(WorldpayWpgErrorCode.INVALID_ORDER_DETAILS)).isTrue();
                });

        assertThatThrownBy(() -> client.inquireOrder(
                AUTH, new WorldpayWpgOrderInquiryRequest("MERCHANT_01", "ORD-401")))
                .isInstanceOf(WorldpayWpgApiException.class)
                .satisfies(ex -> {
                    WorldpayWpgApiException apiEx = (WorldpayWpgApiException) ex;
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.matches(WorldpayWpgErrorCode.AUTHENTICATION_ERROR)).isTrue();
                });

        server.verify();
    }

    private static String expectedBasic() {
        String raw = "wpg_mod_user:wpg_mod_pass";
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
