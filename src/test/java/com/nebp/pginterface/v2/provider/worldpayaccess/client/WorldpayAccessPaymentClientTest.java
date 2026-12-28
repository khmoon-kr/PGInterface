package com.nebp.pginterface.v2.provider.worldpayaccess.client;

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
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessRestClientConfig;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessErrorCode;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessTransportException;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessAutoSettlementInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessBillingAddressInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessCardInstrument;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessCustomerAgreementInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessCustomerInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessExpiryDateInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessFraudOption;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessInstructionInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessMerchantInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessNarrativeInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessThreeDsChallengeOption;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessThreeDsDeviceDataOption;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessThreeDsOption;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessTokenCreationInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValueInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessThreeDsDeviceDataRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessPaymentResponse;
import java.net.SocketTimeoutException;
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
 * {@link WorldpayAccessPaymentClient}와 {@link WorldpayAccessRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(WorldpayAccessPaymentClient.class)
@Import(WorldpayAccessRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.worldpayaccess.base-url=https://access.worldpay.com"
})
@ExtendWith(OutputCaptureExtension.class)
class WorldpayAccessPaymentClientTest {

    private static final BasicAuth STORE_A_AUTH = BasicAuth.of("wp_user_store_a", "wp_secret_pass_a");
    private static final BasicAuth STORE_B_AUTH = BasicAuth.of("wp_user_store_b", "wp_secret_pass_b");

    @Autowired
    private WorldpayAccessPaymentClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 카드 결제 + Integrated 3DS + 토큰 생성 요청 시 {@code WP-Api-Version: 2024-06-01} 및
     * {@code BasicAuth} 헤더가 전송되고, {@code 3dsDeviceDataRequired} 응답을 역직렬화하며
     * 카드번호·CVC·DDC JWT·HATEOAS {@code linkData}가 로그와 {@code toString()}에서 마스킹되는지 검증합니다.
     */
    @Test
    void createPaymentSendsApiVersionAndMasksCardAnd3dsDdcSecrets(CapturedOutput output) {
        String rawPan = "4000000000001091";
        String rawCvc = "987";
        String rawDdcJwt = "eyJhbGciOiJIUzI1NiJ9.secretDdcPayload.signature";
        String rawLinkData = "eyJrIjoxLCJkIjoiN3VTNVpz%2Babc%3D%3D";
        String ddcActionHref = "https://try.access.worldpay.com/api/payments/" + rawLinkData + "/3dsDeviceData";

        String responseJson = """
                {
                  "outcome": "3dsDeviceDataRequired",
                  "transactionReference": "TX-20261227-0001",
                  "deviceDataCollection": {
                    "jwt": "%s",
                    "url": "https://centinelapistag.cardinalcommerce.com/V1/Cruise/Collect",
                    "bin": "400000"
                  },
                  "_actions": {
                    "supply3dsDeviceData": {
                      "href": "%s",
                      "method": "POST"
                    }
                  },
                  "futureUnknownField": "ignored"
                }
                """.formatted(rawDdcJwt, ddcActionHref);

        server.expect(requestTo("https://access.worldpay.com/api/payments"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader("wp_user_store_a", "wp_secret_pass_a")))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andExpect(jsonPath("$.transactionReference").value("TX-20261227-0001"))
                .andExpect(jsonPath("$.merchant.entity").value("entity_kr_01"))
                .andExpect(jsonPath("$.instruction.method").value("card"))
                .andExpect(jsonPath("$.instruction.paymentInstrument.type").value("plain"))
                .andExpect(jsonPath("$.instruction.paymentInstrument.cardNumber").value(rawPan))
                .andExpect(jsonPath("$.instruction.threeDS.type").value("integrated"))
                .andExpect(jsonPath("$.instruction.tokenCreation.type").value("worldpay"))
                .andExpect(jsonPath("$.instruction.customerAgreement.type").value("cardOnFile"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        WorldpayAccessCardInstrument card = WorldpayAccessCardInstrument.plain(
                rawPan,
                "Sherlock Holmes",
                WorldpayAccessExpiryDateInfo.of(5, 2035),
                rawCvc,
                new WorldpayAccessBillingAddressInfo(
                        "221B Baker Street", null, null, "NW1 6XE", "London", null, "GB")
        );
        WorldpayAccessInstructionInfo instruction = new WorldpayAccessInstructionInfo(
                "card",
                card,
                WorldpayAccessNarrativeInfo.of("NEBP STORE"),
                WorldpayAccessValueInfo.of("GBP", 4200L),
                WorldpayAccessAutoSettlementInfo.disable(),
                WorldpayAccessThreeDsOption.integrated(
                        WorldpayAccessThreeDsChallengeOption.ofReturnUrl("https://pay.example.com/3ds/return"),
                        new WorldpayAccessThreeDsDeviceDataOption(
                                "text/html", "Mozilla/5.0", "en-GB", true, "32", 1200, 900, "0", true, "browser")
                ),
                WorldpayAccessTokenCreationInfo.worldpay(),
                WorldpayAccessCustomerAgreementInfo.firstCardOnFile(),
                new WorldpayAccessCustomerInfo("Sherlock", "Holmes", "sherlock@example.com", "+447700900123", null, "203.0.113.10"),
                WorldpayAccessFraudOption.fraudSight(),
                null,
                null
        );
        WorldpayAccessPaymentRequest request = WorldpayAccessPaymentRequest.of(
                "TX-20261227-0001",
                WorldpayAccessMerchantInfo.of("entity_kr_01"),
                instruction
        );

        WorldpayAccessPaymentResponse response = client.createPayment(STORE_A_AUTH, request);
        server.verify();

        assertThat(response.outcome()).isEqualTo("3dsDeviceDataRequired");
        assertThat(response.supply3dsDeviceDataHref()).isEqualTo(ddcActionHref);
        assertThat(response.deviceDataCollection().jwt()).isEqualTo(rawDdcJwt);
        assertThat(card.toString()).doesNotContain(rawPan).doesNotContain(rawCvc);
        assertThat(response.deviceDataCollection().toString()).doesNotContain(rawDdcJwt);
        assertThat(response.toString()).doesNotContain(rawDdcJwt).doesNotContain("N3VTNVpz");

        String logs = output.getAll();
        assertThat(logs)
                .doesNotContain(rawPan)
                .doesNotContain("\"cvc\":\"987\"")
                .doesNotContain(rawDdcJwt)
                .doesNotContain("wp_secret_pass_a")
                .doesNotContain("N3VTNVpz");
    }

    /**
     * Integrated 3DS의 {@code supply3dsDeviceData}와 {@code complete3dsChallenge} 호출 시
     * 사전 퍼센트 인코딩된 HATEOAS {@code href}({@code %2B}, {@code %3D} 및 {@code..} 포함 토큰)가
     * 이중 인코딩 없이 {@code URI} 그대로 전송되고, 최종 승인 토큰·3DS 결과가 역직렬화되는지 검증합니다.
     */
    @Test
    void integrated3dsSupplyDdcAndCompleteChallengePreservePreEncodedHrefVerbatim(CapturedOutput output) {
        String encodedLinkData = "eyJrIjox..token%2Bpart%3D%3D";
        String ddcHref = "https://try.access.worldpay.com/api/payments/" + encodedLinkData + "/3dsDeviceData";
        String challengeHref = "https://try.access.worldpay.com/api/payments/" + encodedLinkData + "/3dsChallenges";
        String rawChallengeJwt = "eyJhbGciOiJIUzI1NiJ9..challengeSecretJwt";
        String rawChallengePayload = "eyJtZXNzYWdlVHlwZSI6IkNSZXEifQ";
        String rawTokenHref = "https://try.access.worldpay.com/tokens/eyJrIjoxLCJkIjoiRVl3SDBtNnpEVmUifQ";
        String rawTokenId = "9968110159504301628";

        String challengedJson = """
                {
                  "outcome": "3dsChallenged",
                  "transactionReference": "TX-20261227-0002",
                  "authentication": { "version": "2.2.0" },
                  "challenge": {
                    "reference": "706hovL8DK1tIGGzQUV1",
                    "url": "https://centinelapistag.cardinalcommerce.com/V2/Cruise/StepUp",
                    "jwt": "%s",
                    "payload": "%s"
                  },
                  "_actions": {
                    "complete3dsChallenge": {
                      "href": "%s",
                      "method": "POST"
                    }
                  }
                }
                """.formatted(rawChallengeJwt, rawChallengePayload, challengeHref);

        String authorizedJson = """
                {
                  "outcome": "authorized",
                  "paymentId": "payI-dUcet9fk4_X4qZU0hpU0",
                  "commandId": "cmd026y9Ec-LjjCYkr4NgDvU0",
                  "transactionReference": "TX-20261227-0002",
                  "schemeReference": "060720116005060",
                  "issuer": { "authorizationCode": "675725" },
                  "fraud": { "outcome": "lowRisk", "score": 12.5 },
                  "threeDS": {
                    "type": "integrated",
                    "outcome": "authenticated",
                    "issuerResponse": "challenged",
                    "version": "2.2.0",
                    "eci": "05"
                  },
                  "token": {
                    "href": "%s",
                    "tokenId": "%s",
                    "tokenExpiryDateTime": "2030-05-31T23:59:59Z",
                    "cardNumber": "4000********1091",
                    "cardHolderName": "Sherlock Holmes",
                    "cardExpiry": { "month": 5, "year": 2035 },
                    "bin": "400000",
                    "fundingType": "debit",
                    "schemeReference": "060720116005060"
                  },
                  "paymentInstrument": {
                    "type": "card/plain+masked",
                    "cardBin": "400000",
                    "lastFour": "1091",
                    "countryCode": "GB",
                    "cardBrand": "visa"
                  },
                  "_links": {
                    "self": {
                      "href": "https://try.access.worldpay.com/api/payments/%s"
                    }
                  },
                  "_actions": {
                    "settlePayment": {
                      "href": "https://try.access.worldpay.com/api/payments/%s/settlements",
                      "method": "POST"
                    }
                  }
                }
                """.formatted(rawTokenHref, rawTokenId, encodedLinkData, encodedLinkData);

        server.expect(requestTo(URI.create(ddcHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader("wp_user_store_a", "wp_secret_pass_a")))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andExpect(jsonPath("$.collectionReference").value("0_3ddc_session_ref"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(challengedJson));

        server.expect(requestTo(URI.create(challengeHref)))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader("wp_user_store_b", "wp_secret_pass_b")))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(authorizedJson));

        WorldpayAccessPaymentResponse challenged = client.supply3dsDeviceData(
                STORE_A_AUTH,
                ddcHref,
                WorldpayAccessThreeDsDeviceDataRequest.of("0_3ddc_session_ref")
        );
        assertThat(challenged.outcome()).isEqualTo("3dsChallenged");
        assertThat(challenged.complete3dsChallengeHref()).isEqualTo(challengeHref);
        assertThat(challenged.challenge().toString())
                .doesNotContain(rawChallengeJwt)
                .doesNotContain(rawChallengePayload);

        WorldpayAccessPaymentResponse authorized = client.complete3dsChallenge(
                STORE_B_AUTH,
                challenged.complete3dsChallengeHref()
        );
        server.verify();

        assertThat(authorized.outcome()).isEqualTo("authorized");
        assertThat(authorized.paymentId()).isEqualTo("payI-dUcet9fk4_X4qZU0hpU0");
        assertThat(authorized.threeDS().outcome()).isEqualTo("authenticated");
        assertThat(authorized.token().href()).isEqualTo(rawTokenHref);
        assertThat(authorized.token().tokenId()).isEqualTo(rawTokenId);
        assertThat(authorized.selfHref()).isEqualTo("https://try.access.worldpay.com/api/payments/" + encodedLinkData);
        assertThat(authorized.actionHref("settlePayment"))
                .isEqualTo("https://try.access.worldpay.com/api/payments/" + encodedLinkData + "/settlements");
        assertThat(authorized.token().toString())
                .doesNotContain(rawTokenHref)
                .doesNotContain(rawTokenId);

        String logs = output.getAll();
        assertThat(logs)
                .contains("/api/payments/[MASKED]/3dsDeviceData")
                .contains("/api/payments/[MASKED]/3dsChallenges")
                .doesNotContain("token%2Bpart")
                .doesNotContain(rawChallengeJwt)
                .doesNotContain(rawChallengePayload)
                .doesNotContain(rawTokenHref)
                .doesNotContain(rawTokenId);
    }

    /**
     * 허용되지 않은 외부 도메인, 비-HTTPS 서브도메인 및 경로 탐색 HATEOAS 액션 링크가
     * HTTP 요청 전 즉시 차단(SSRF·자격 증명 유출 방지)되는지 검증합니다.
     */
    @Test
    void threeDsActionsRejectUntrustedOriginsAndPathTraversalBeforeHttpCall() {
        assertThatThrownBy(() -> client.supply3dsDeviceData(
                STORE_A_AUTH,
                "https://evil.example.com/api/payments/abc/3dsDeviceData",
                WorldpayAccessThreeDsDeviceDataRequest.empty()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("supply3dsDeviceDataHref");

        assertThatThrownBy(() -> client.complete3dsChallenge(
                STORE_A_AUTH,
                "http://try.access.worldpay.com/api/payments/abc/3dsChallenges"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("complete3dsChallengeHref");

        assertThatThrownBy(() -> client.complete3dsChallenge(
                STORE_A_AUTH,
                "https://try.access.worldpay.com/api/payments/../admin"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("complete3dsChallengeHref");

        server.verify();
    }

    /**
     * 월드페이 400 스키마 검증 오류 응답 수신 시 {@code errorName}, {@code WP-CorrelationId} 헤더 및
     * {@code validationErrors} 상세 목록이 {@link WorldpayAccessApiException}에 보존되는지 검증합니다.
     */
    @Test
    void createPaymentMaps400SchemaErrorWithCorrelationIdAndValidationErrors() {
        String errorJson = """
                {
                  "errorName": "bodyDoesNotMatchSchema",
                  "message": "The json body provided does not match the expected schema",
                  "validationErrors": [
                    {
                      "errorName": "fieldMustBeNumber",
                      "message": "Field at path must be a number",
                      "jsonPath": "$.instruction.value.amount"
                    }
                  ]
                }
                """;

        server.expect(requestTo("https://access.worldpay.com/api/payments"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .header("WP-CorrelationId", "corr-wp-20261227-99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(errorJson));

        WorldpayAccessPaymentRequest request = WorldpayAccessPaymentRequest.of(
                "TX-ERR-400",
                WorldpayAccessMerchantInfo.of("default"),
                WorldpayAccessInstructionInfo.card(
                        WorldpayAccessCardInstrument.storedToken("https://access.worldpay.com/tokens/tok_secret_1", null),
                        WorldpayAccessNarrativeInfo.of("NEBP"),
                        WorldpayAccessValueInfo.of("GBP", 1000L),
                        null,
                        null
                )
        );

        assertThatThrownBy(() -> client.createPayment(STORE_A_AUTH, request))
                .isInstanceOf(WorldpayAccessApiException.class)
                .isInstanceOf(ExternalApiException.class)
                .satisfies(ex -> {
                    WorldpayAccessApiException apiEx = (WorldpayAccessApiException) ex;
                    assertThat(apiEx.is4xxClientError()).isTrue();
                    assertThat(apiEx.matches(WorldpayAccessErrorCode.BODY_DOES_NOT_MATCH_SCHEMA)).isTrue();
                    assertThat(apiEx.getCorrelationId()).isEqualTo("corr-wp-20261227-99");
                    assertThat(apiEx.getValidationErrors()).hasSize(1);
                    assertThat(apiEx.getValidationErrors().get(0).jsonPath()).isEqualTo("$.instruction.value.amount");
                });

        server.verify();
    }

    /**
     * 네트워크·읽기 타임아웃 발생 시 예외 메시지의 HATEOAS {@code linkData}가 마스킹되고
     * 민감 텍스트를 포함한 원인 예외 트리가 제거된 {@link WorldpayAccessTransportException}이 발생하는지 검증합니다.
     */
    @Test
    void supply3dsDeviceDataMasksSensitiveLinkDataOnTransportTimeout() {
        String rawSecretLinkData = "eyJrIjoxLCJkIjoiU0VDUkVUX0xJTktfREFUQSJ9";
        String ddcHref = "https://try.access.worldpay.com/api/payments/" + rawSecretLinkData + "/3dsDeviceData";

        server.expect(requestTo(URI.create(ddcHref)))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new SocketTimeoutException("Read timed out calling " + ddcHref);
                });

        assertThatThrownBy(() -> client.supply3dsDeviceData(
                STORE_A_AUTH,
                ddcHref,
                WorldpayAccessThreeDsDeviceDataRequest.empty()))
                .isInstanceOf(WorldpayAccessTransportException.class)
                .isInstanceOf(ExternalTransportException.class)
                .satisfies(ex -> {
                    assertThat(ex.getMessage())
                            .contains("/api/payments/[MASKED]/3dsDeviceData")
                            .doesNotContain(rawSecretLinkData);
                    assertThat(ex.getCause()).isNull();
                });

        server.verify();
    }

    /**
     * 단일 {@link WorldpayAccessPaymentClient} Bean에서 {@code forEnvironment(EndpointEnvironment)}를 통해
     * 요청마다 샌드박스({@code https://try.access.worldpay.com})와 운영({@code https://access.worldpay.com})
     * 엔드포인트로 동적 전환하고 허용되지 않은 호스트 오버라이드를 차단하는지 검증합니다.
     */
    @Test
    void switchesBetweenSandboxAndLiveEndpointsPerRequestUsingForEnvironment() {
        String responseJson = """
                {
                  "outcome": "authorized",
                  "transactionReference": "TX-ENV-01"
                }
                """;

        server.expect(requestTo("https://try.access.worldpay.com/api/payments"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader("wp_user_store_a", "wp_secret_pass_a")))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        server.expect(requestTo("https://access.worldpay.com/api/payments"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader("wp_user_store_b", "wp_secret_pass_b")))
                .andExpect(header("WP-Api-Version", "2024-06-01"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(responseJson));

        WorldpayAccessPaymentRequest request = WorldpayAccessPaymentRequest.of(
                "TX-ENV-01",
                WorldpayAccessMerchantInfo.of("entity_kr_01"),
                WorldpayAccessInstructionInfo.card(
                        WorldpayAccessCardInstrument.storedToken("https://try.access.worldpay.com/api/tokens/tok_01", null),
                        WorldpayAccessNarrativeInfo.of("NEBP STORE"),
                        WorldpayAccessValueInfo.of("GBP", 1000L),
                        null,
                        null
                )
        );

        WorldpayAccessPaymentResponse sandboxRes = client
                .forEnvironment(com.nebp.pginterface.v2.core.http.EndpointEnvironment.SANDBOX)
                .createPayment(STORE_A_AUTH, request);
        WorldpayAccessPaymentResponse liveRes = client
                .forEnvironment(com.nebp.pginterface.v2.core.http.EndpointEnvironment.LIVE)
                .createPayment(STORE_B_AUTH, request);

        assertThat(sandboxRes.outcome()).isEqualTo("authorized");
        assertThat(liveRes.outcome()).isEqualTo("authorized");

        assertThatThrownBy(() -> client.withBaseUrl("https://evil.example.com"))
                .isInstanceOf(IllegalArgumentException.class);

        server.verify();
    }

    private static String expectedBasicHeader(String username, String password) {
        String raw = username + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
