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

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgRestClientConfig;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgErrorCode;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgTransportException;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAddressInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgBrowserInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCardDetails;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCreateTokenOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgExpiryDateInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgSessionInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgShopperInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgStoredCredentialsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgThreeDsFlexOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgTokenInstrument;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgThreeDsCompleteRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgPaymentResponse;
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
 * {@link WorldpayWpgPaymentClient}와 {@link WorldpayWpgRestClientConfig}의 XML 직렬화·역직렬화,
 * 3DS Flex {@code Set-Cookie}/{@code Cookie} 전달, XXE 방어, HTTP 200 내 {@code <reply><error>} 예외 변환 및
 * Zero-Leak 로그 마스킹을 {@code @RestClientTest}로 검증하는 슬라이스 테스트입니다.
 */
@RestClientTest(WorldpayWpgPaymentClient.class)
@Import(WorldpayWpgRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.worldpaywpg.base-url=https://secure.worldpay.com"
})
@ExtendWith(OutputCaptureExtension.class)
class WorldpayWpgPaymentClientTest {

    private static final String ENDPOINT = "https://secure.worldpay.com/jsp/merchant/xml/paymentService.jsp";
    private static final MediaType TEXT_XML_UTF8 = new MediaType("text", "xml", StandardCharsets.UTF_8);
    private static final BasicAuth STORE_A_AUTH = BasicAuth.of("wpg_xml_user_a", "wpg_xml_secret_a");
    private static final BasicAuth STORE_B_AUTH = BasicAuth.of("wpg_xml_user_b", "wpg_xml_secret_b");

    @Autowired
    private WorldpayWpgPaymentClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * Direct 카드 결제 + 3DS Flex 요청 시 {@code text/xml; charset=UTF-8}과 {@code Idempotency-Key}가 전송되고,
     * 3DS2 Challenge 응답의 {@code Set-Cookie} {@code machine} 쿠키가 추출되어 2차 {@code completeThreeDs}의
     * {@code Cookie} 헤더로 회신되며 모든 민감 태그·쿠키가 마스킹되는지 검증합니다.
     */
    @Test
    void authorizeAndCompleteThreeDsPreserveStickyCookieAndMaskXmlSecrets(CapturedOutput output) {
        String rawPan = "4444333322221111";
        String rawCvc = "739";
        String rawChallengePayload = "P.25de9db33221a55eedc6ac352b927a8cSecretPayload";
        String rawCookie = "machine=0aa20016;path=/";
        String rawPaymentTokenId = "9902019934757792074";

        String challengeXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN"
                  "http://dtd.worldpay.com/paymentService_v1.dtd">
                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                  <reply>
                    <orderStatus orderCode="ORD-WPG-3DS-01">
                      <challengeRequired>
                        <threeDSChallengeDetails>
                          <threeDSVersion>2.2.0</threeDSVersion>
                          <transactionId3DS>rUT8fLKDviHXr8aUn3l1</transactionId3DS>
                          <acsURL><![CDATA[https://acs.issuer.example.com/stepup]]></acsURL>
                          <payload>%s</payload>
                        </threeDSChallengeDetails>
                      </challengeRequired>
                    </orderStatus>
                  </reply>
                </paymentService>
                """.formatted(rawChallengePayload);

        String authorisedXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN"
                  "http://dtd.worldpay.com/paymentService_v1.dtd">
                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                  <reply>
                    <orderStatus orderCode="ORD-WPG-3DS-01">
                      <payment>
                        <paymentMethod>VISA_CREDIT-SSL</paymentMethod>
                        <amount value="5000" currencyCode="GBP" exponent="2" debitCreditIndicator="credit"/>
                        <lastEvent>AUTHORISED</lastEvent>
                        <AuthorisationId id="622206"/>
                        <CVCResultCode description="APPROVED"/>
                        <AVSResultCode description="APPROVED"/>
                        <cardNumber>4444********1111</cardNumber>
                        <riskScore value="0"/>
                        <schemeResponse>
                          <transactionIdentifier>019283746554433</transactionIdentifier>
                        </schemeResponse>
                      </payment>
                      <token>
                        <authenticatedShopperID>SHOPPER-99</authenticatedShopperID>
                        <tokenEventReference>TOK_REF_01</tokenEventReference>
                        <tokenReason>SUBSCRIPTION</tokenReason>
                        <tokenDetails tokenEvent="NEW">
                          <paymentTokenID>%s</paymentTokenID>
                        </tokenDetails>
                        <paymentInstrument>
                          <cardDetails>
                            <expiryDate><date month="05" year="2032"/></expiryDate>
                            <cardHolderName>A Shopper</cardHolderName>
                            <derived>
                              <cardBrand>VISA</cardBrand>
                              <cardSubBrand>VISA_CREDIT</cardSubBrand>
                              <issuerCountryCode>GB</issuerCountryCode>
                              <obfuscatedPAN>4444********1111</obfuscatedPAN>
                              <bin>444433</bin>
                            </derived>
                          </cardDetails>
                        </paymentInstrument>
                      </token>
                    </orderStatus>
                  </reply>
                </paymentService>
                """.formatted(rawPaymentTokenId);

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasic("wpg_xml_user_a", "wpg_xml_secret_a")))
                .andExpect(header(HttpHeaders.CONTENT_TYPE, TEXT_XML_UTF8.toString()))
                .andExpect(header("Idempotency-Key", "idem-wpg-001"))
                .andExpect(content().string(containsString("merchantCode=\"MERCHANT_KR_01\"")))
                .andExpect(content().string(containsString("<CARD-SSL><cardNumber>" + rawPan + "</cardNumber>")))
                .andExpect(content().string(containsString("<date month=\"05\" year=\"2032\"")))
                .andExpect(content().string(containsString("<storedCredentials usage=\"FIRST\" customerInitiatedReason=\"RECURRING\">")))
                .andExpect(content().string(containsString("<createToken tokenScope=\"shopper\">")))
                .andExpect(content().string(containsString("dfReferenceId=\"ddc-session-uuid-1\"")))
                .andRespond(withStatus(HttpStatus.OK)
                        .header(HttpHeaders.SET_COOKIE, rawCookie)
                        .contentType(TEXT_XML_UTF8)
                        .body(challengeXml));

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasic("wpg_xml_user_b", "wpg_xml_secret_b")))
                .andExpect(header(HttpHeaders.COOKIE, rawCookie))
                .andExpect(content().string(containsString("<info3DSecure><completedAuthentication/>")))
                .andExpect(content().string(containsString("<session id=\"sess-01\"")))
                .andRespond(withSuccess(authorisedXml, TEXT_XML_UTF8));

        WorldpayWpgCardDetails card = WorldpayWpgCardDetails.cardSsl(
                rawPan,
                WorldpayWpgExpiryDateInfo.of(5, 2032),
                "A Shopper",
                rawCvc,
                new WorldpayWpgAddressInfo("A", "Shopper", "47A", null, null, "CB94BQ", "Cambridge", null, "GB", null)
        );
        WorldpayWpgPaymentRequest request = new WorldpayWpgPaymentRequest(
                "MERCHANT_KR_01",
                "ORD-WPG-3DS-01",
                null,
                "Monthly Subscription",
                WorldpayWpgAmountInfo.of("GBP", 2, 5000L),
                null,
                card,
                null,
                new WorldpayWpgSessionInfo("203.0.113.5", "sess-01"),
                WorldpayWpgStoredCredentialsInfo.firstRecurring(),
                null,
                new WorldpayWpgShopperInfo(
                        "shopper@example.com",
                        "SHOPPER-99",
                        new WorldpayWpgBrowserInfo("text/html", "Mozilla/5.0", "0", "en-GB", true, true, "24", 1080, 1920)
                ),
                WorldpayWpgCreateTokenOption.shopper("TOK_REF_01", "SUBSCRIPTION"),
                new WorldpayWpgThreeDsFlexOption("ddc-session-uuid-1", "390x400", "challengeMandated"),
                null,
                "ECOMMERCE"
        );

        WorldpayWpgPaymentResponse step1 = client.authorize(STORE_A_AUTH, request, "idem-wpg-001");
        assertThat(step1.isChallengeRequired()).isTrue();
        assertThat(step1.machineCookie()).isEqualTo(rawCookie);
        assertThat(step1.challenge().threeDsVersion()).isEqualTo("2.2.0");
        assertThat(step1.challenge().acsUrl()).isEqualTo("https://acs.issuer.example.com/stepup");
        assertThat(step1.toString()).doesNotContain(rawCookie).doesNotContain(rawChallengePayload);
        assertThat(card.toString()).doesNotContain(rawPan).doesNotContain(rawCvc);

        WorldpayWpgPaymentResponse step2 = client.completeThreeDs(
                STORE_B_AUTH,
                WorldpayWpgThreeDsCompleteRequest.threeDs2("MERCHANT_KR_01", "ORD-WPG-3DS-01", "sess-01"),
                step1.machineCookie()
        );
        server.verify();

        assertThat(step2.isChallengeRequired()).isFalse();
        assertThat(step2.lastEvent()).isEqualTo("AUTHORISED");
        assertThat(step2.payment().authorisationId()).isEqualTo("622206");
        assertThat(step2.payment().schemeTransactionIdentifier()).isEqualTo("019283746554433");
        assertThat(step2.token().paymentTokenId()).isEqualTo(rawPaymentTokenId);
        assertThat(step2.token().bin()).isEqualTo("444433");
        assertThat(step2.token().toString()).doesNotContain(rawPaymentTokenId);

        String logs = output.getAll();
        assertThat(logs)
                .doesNotContain(rawPan)
                .doesNotContain("<cvc>739</cvc>")
                .doesNotContain(rawChallengePayload)
                .doesNotContain(rawPaymentTokenId)
                .doesNotContain("0aa20016")
                .doesNotContain("wpg_xml_secret_a");
    }

    /**
     * 저장된 WPG 토큰({@code <TOKEN-SSL>})과 {@code storedCredentials usage="USED"}로
     * MIT 후속 과금을 수행하고 토큰 ID가 로그에서 마스킹되는지 검증합니다.
     */
    @Test
    void authorizeWithStoredTokenSubmitsTokenSslAndMasksTokenId(CapturedOutput output) {
        String rawTokenId = "9902019934757700001";
        String replyXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                  <reply>
                    <orderStatus orderCode="ORD-MIT-01">
                      <payment>
                        <paymentMethod>VISA_CREDIT-SSL</paymentMethod>
                        <amount value="5000" currencyCode="GBP" exponent="2"/>
                        <lastEvent>AUTHORISED</lastEvent>
                      </payment>
                    </orderStatus>
                  </reply>
                </paymentService>
                """;

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("<TOKEN-SSL tokenScope=\"shopper\"><paymentTokenID>" + rawTokenId + "</paymentTokenID></TOKEN-SSL>")))
                .andExpect(content().string(containsString("<storedCredentials usage=\"USED\" merchantInitiatedReason=\"RECURRING\"><schemeTransactionIdentifier>019283746554433</schemeTransactionIdentifier></storedCredentials>")))
                .andRespond(withSuccess(replyXml, TEXT_XML_UTF8));

        WorldpayWpgTokenInstrument tokenInstrument = WorldpayWpgTokenInstrument.shopperToken(rawTokenId, null);
        WorldpayWpgPaymentRequest mitRequest = WorldpayWpgPaymentRequest.ofToken(
                "MERCHANT_KR_01",
                "ORD-MIT-01",
                "Recurring Renewal",
                WorldpayWpgAmountInfo.of("GBP", 2, 5000L),
                tokenInstrument,
                WorldpayWpgStoredCredentialsInfo.subsequentRecurringMit("019283746554433"),
                new WorldpayWpgShopperInfo(null, "SHOPPER-99", null)
        );

        WorldpayWpgPaymentResponse response = client.authorize(STORE_A_AUTH, mitRequest);
        server.verify();

        assertThat(response.lastEvent()).isEqualTo("AUTHORISED");
        assertThat(tokenInstrument.toString()).doesNotContain(rawTokenId);
        assertThat(output.getAll()).doesNotContain(rawTokenId);
    }

    /**
     * HTTP {@code 200 OK} 응답 내부의 {@code <reply><error code="5">} 및
     * {@code <orderStatus><error code="7">}가 {@link WorldpayWpgApiException}으로 변환되는지 검증합니다.
     */
    @Test
    void authorizeConvertsHttp200XmlReplyErrorIntoWorldpayWpgApiException() {
        String orderErrorXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                  <reply>
                    <orderStatus orderCode="ORD-ERR-7">
                      <error code="7"><![CDATA[Invalid payment details: card expired]]></error>
                    </orderStatus>
                  </reply>
                </paymentService>
                """;

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(orderErrorXml, TEXT_XML_UTF8));

        WorldpayWpgPaymentRequest request = WorldpayWpgPaymentRequest.ofToken(
                "MERCHANT_KR_01",
                "ORD-ERR-7",
                "Test Error",
                WorldpayWpgAmountInfo.of("GBP", 2, 1000L),
                WorldpayWpgTokenInstrument.merchantToken("tok_expired_1", null),
                null,
                null
        );

        assertThatThrownBy(() -> client.authorize(STORE_A_AUTH, request))
                .isInstanceOf(WorldpayWpgApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    WorldpayWpgApiException apiEx = (WorldpayWpgApiException) ex;
                    assertThat(apiEx.isXmlReplyError()).isTrue();
                    assertThat(apiEx.matches(WorldpayWpgErrorCode.INVALID_PAYMENT_DETAILS)).isTrue();
                    assertThat(apiEx.getOrderCode()).isEqualTo("ORD-ERR-7");
                    assertThat(apiEx.getErrorMessage()).contains("Invalid payment details");
                });

        server.verify();
    }

    /**
     * 악의적인 외부 엔티티(XXE) 선언이 포함된 XML 응답에서 로컬 파일({@code /etc/passwd}) 읽기가
     * 완전히 차단되는지, 그리고 네트워크 타임아웃 시 민감 XML 태그가 마스킹되는지 검증합니다.
     */
    @Test
    void parserBlocksXxeExternalEntityExpansionAndMasksTransportTimeout() {
        String xxeAttemptXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE paymentService [
                  <!ENTITY xxe SYSTEM "file:///etc/passwd">
                ]>
                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                  <reply>
                    <orderStatus orderCode="ORD-XXE-01">
                      <payment>
                        <paymentMethod>VISA-SSL</paymentMethod>
                        <lastEvent>AUTHORISED&xxe;</lastEvent>
                      </payment>
                    </orderStatus>
                  </reply>
                </paymentService>
                """;

        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(xxeAttemptXml, TEXT_XML_UTF8));

        String secretPan = "4444333322229999";
        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andRespond(req -> {
                    throw new SocketTimeoutException(
                            "Timeout sending <cardNumber>" + secretPan + "</cardNumber>");
                });

        WorldpayWpgPaymentRequest req = WorldpayWpgPaymentRequest.ofToken(
                "MERCHANT_KR_01",
                "ORD-XXE-01",
                "XXE Test",
                WorldpayWpgAmountInfo.of("GBP", 2, 100L),
                WorldpayWpgTokenInstrument.merchantToken("tok_xxe_1", null),
                null,
                null
        );

        WorldpayWpgPaymentResponse parsed = client.authorize(STORE_A_AUTH, req);
        assertThat(parsed.lastEvent()).doesNotContain("root:");

        assertThatThrownBy(() -> client.authorize(STORE_A_AUTH, req))
                .isInstanceOf(WorldpayWpgTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("<cardNumber>[MASKED]</cardNumber>")
                            .doesNotContain(secretPan);
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }

    /**
     * 단일 {@link WorldpayWpgPaymentClient} Bean에서 {@code forEnvironment(EndpointEnvironment)}를 통해
     * 샌드박스({@code https://secure-test.worldpay.com})와 운영({@code https://secure.worldpay.com})
     * XML 엔드포인트로 동적 전환하고 비허용 도메인을 거부하는지 검증합니다.
     */
    @Test
    void switchesBetweenSandboxAndLiveEndpointsPerRequestUsingForEnvironment() {
        String okXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                  <reply>
                    <orderStatus orderCode="ORD-WPG-ENV-01">
                      <payment>
                        <paymentMethod>VISA-SSL</paymentMethod>
                        <lastEvent>AUTHORISED</lastEvent>
                      </payment>
                    </orderStatus>
                  </reply>
                </paymentService>
                """;

        server.expect(requestTo("https://secure-test.worldpay.com/jsp/merchant/xml/paymentService.jsp"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasic("wpg_xml_user_a", "wpg_xml_secret_a")))
                .andRespond(withSuccess(okXml, TEXT_XML_UTF8));

        server.expect(requestTo("https://secure.worldpay.com/jsp/merchant/xml/paymentService.jsp"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasic("wpg_xml_user_b", "wpg_xml_secret_b")))
                .andRespond(withSuccess(okXml, TEXT_XML_UTF8));

        WorldpayWpgPaymentRequest req = WorldpayWpgPaymentRequest.ofToken(
                "MERCHANT_KR_01",
                "ORD-WPG-ENV-01",
                "Env Routing Test",
                WorldpayWpgAmountInfo.of("GBP", 2, 1200L),
                WorldpayWpgTokenInstrument.merchantToken("tok_env_01", null),
                null,
                null
        );

        WorldpayWpgPaymentResponse sandboxRes = client
                .forEnvironment(com.nebp.pginterface.v2.core.http.EndpointEnvironment.SANDBOX)
                .authorize(STORE_A_AUTH, req);
        WorldpayWpgPaymentResponse liveRes = client
                .forEnvironment(com.nebp.pginterface.v2.core.http.EndpointEnvironment.LIVE)
                .authorize(STORE_B_AUTH, req);

        assertThat(sandboxRes.lastEvent()).isEqualTo("AUTHORISED");
        assertThat(liveRes.lastEvent()).isEqualTo("AUTHORISED");

        assertThatThrownBy(() -> client.withBaseUrl("https://attacker.example.com"))
                .isInstanceOf(IllegalArgumentException.class);

        server.verify();
    }

    private static String expectedBasic(String user, String pass) {
        String raw = user + ":" + pass;
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
