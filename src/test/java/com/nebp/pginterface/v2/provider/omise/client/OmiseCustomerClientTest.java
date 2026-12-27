package com.nebp.pginterface.v2.provider.omise.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.omise.config.OmiseRestClientConfig;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseApiException;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseErrorCode;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCardUpdateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCustomerCreateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCustomerUpdateRequest;
import com.nebp.pginterface.v2.provider.omise.response.OmiseCardResponse;
import com.nebp.pginterface.v2.provider.omise.response.OmiseCustomerResponse;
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
 * {@link OmiseCustomerClient}와 {@link OmiseRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(OmiseCustomerClient.class)
@Import(OmiseRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.omise.base-url=https://api.omise.co"
})
@ExtendWith(OutputCaptureExtension.class)
class OmiseCustomerClientTest {

    private static final String RAW_SECRET_JP = "skey_test_storejp55443322";
    private static final BasicAuth STORE_JP_AUTH = BasicAuth.of(RAW_SECRET_JP);

    @Autowired
    private OmiseCustomerClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 빌링 고객 생성(카드 토큰 부착), 조회, 수정(카드 추가·기본 카드 변경), 삭제 API 호출 시
     * {@code Omise-Version: 2019-05-29} 헤더가 전송되고 일회용 카드 토큰이 로그 및 {@code toString()}에서
     * 마스킹되는지 검증합니다.
     */
    @Test
    void customerLifecycleMasksCardTokensAndParsesSavedCardsList(CapturedOutput output) {
        String rawInitialToken = "tokn_test_initialCardToken111";
        String rawAddedToken = "tokn_test_addedCardToken222";

        String customerJson = """
                {
                  "object": "customer",
                  "id": "cust_test_01",
                  "livemode": false,
                  "deleted": false,
                  "email": "somchai@example.com",
                  "description": "VIP Member",
                  "default_card": "card_test_01",
                  "cards": {
                    "object": "list",
                    "total": 1,
                    "data": [
                      {
                        "object": "card",
                        "id": "card_test_01",
                        "brand": "Visa",
                        "last_digits": "4242",
                        "expiration_month": 12,
                        "expiration_year": 2029
                      }
                    ]
                  }
                }
                """;

        String deletedCustomerJson = """
                {
                  "object": "customer",
                  "id": "cust_test_01",
                  "deleted": true
                }
                """;

        server.expect(requestTo("https://api.omise.co/customers"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, expectedBasicHeader(RAW_SECRET_JP)))
                .andExpect(header("Omise-Version", "2019-05-29"))
                .andExpect(jsonPath("$.email").value("somchai@example.com"))
                .andExpect(jsonPath("$.card").value(rawInitialToken))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(customerJson));

        server.expect(requestTo("https://api.omise.co/customers/cust_test_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(customerJson));

        server.expect(requestTo("https://api.omise.co/customers/cust_test_01"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(jsonPath("$.card").value(rawAddedToken))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(customerJson));

        server.expect(requestTo("https://api.omise.co/customers/cust_test_01"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(deletedCustomerJson));

        OmiseCustomerCreateRequest createReq =
                OmiseCustomerCreateRequest.of("somchai@example.com", "VIP Member", rawInitialToken);
        OmiseCustomerUpdateRequest updateReq = OmiseCustomerUpdateRequest.attachCard(rawAddedToken);

        OmiseCustomerResponse created = client.createCustomer(STORE_JP_AUTH, createReq);
        OmiseCustomerResponse retrieved = client.getCustomer(STORE_JP_AUTH, created.id());
        OmiseCustomerResponse updated = client.updateCustomer(STORE_JP_AUTH, created.id(), updateReq);
        OmiseCustomerResponse deleted = client.deleteCustomer(STORE_JP_AUTH, created.id());
        server.verify();

        assertThat(retrieved.defaultCard()).isEqualTo("card_test_01");
        assertThat(updated.cards().data()).hasSize(1);
        assertThat(deleted.deleted()).isTrue();

        assertThat(createReq.toString()).doesNotContain(rawInitialToken);
        assertThat(updateReq.toString()).doesNotContain(rawAddedToken);

        String logs = output.getAll();
        assertThat(logs)
                .doesNotContain(RAW_SECRET_JP)
                .doesNotContain(rawInitialToken)
                .doesNotContain(rawAddedToken);
    }

    /**
     * 고객 저장 카드 단건 조회, 만료일·소유자명 수정, 저장 카드 삭제 및 404/경로 탐색 검증을 수행합니다.
     */
    @Test
    void savedCardGetUpdateDeleteAndValidationWorkAsExpected() {
        String cardJson = """
                {
                  "object": "card",
                  "id": "card_test_01",
                  "deleted": false,
                  "brand": "MasterCard",
                  "last_digits": "5454",
                  "name": "Updated Holder",
                  "expiration_month": 8,
                  "expiration_year": 2030
                }
                """;

        String deletedCardJson = """
                {
                  "object": "card",
                  "id": "card_test_01",
                  "deleted": true
                }
                """;

        String notFoundJson = """
                {
                  "object": "error",
                  "location": "https://www.omise.co/api-errors#not-found",
                  "code": "not_found",
                  "message": "card card_missing was not found"
                }
                """;

        server.expect(requestTo("https://api.omise.co/customers/cust_01/cards/card_test_01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(cardJson));

        server.expect(requestTo("https://api.omise.co/customers/cust_01/cards/card_test_01"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(jsonPath("$.expiration_month").value(8))
                .andExpect(jsonPath("$.expiration_year").value(2030))
                .andExpect(jsonPath("$.name").value("Updated Holder"))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(cardJson));

        server.expect(requestTo("https://api.omise.co/customers/cust_01/cards/card_test_01"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(deletedCardJson));

        server.expect(requestTo("https://api.omise.co/customers/cust_01/cards/card_missing"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON).body(notFoundJson));

        OmiseCardResponse card = client.getCard(STORE_JP_AUTH, "cust_01", "card_test_01");
        OmiseCardResponse updated = client.updateCard(
                STORE_JP_AUTH,
                "cust_01",
                "card_test_01",
                new OmiseCardUpdateRequest(8, 2030, "Updated Holder", "Tokyo", "100-0001", null, null, null, null)
        );
        OmiseCardResponse deleted = client.deleteCard(STORE_JP_AUTH, "cust_01", "card_test_01");

        assertThat(card.lastDigits()).isEqualTo("5454");
        assertThat(updated.expirationYear()).isEqualTo(2030);
        assertThat(deleted.deleted()).isTrue();

        assertThatThrownBy(() -> client.deleteCard(STORE_JP_AUTH, "cust_01", "card_missing"))
                .isInstanceOf(OmiseApiException.class)
                .satisfies(ex -> assertThat(((OmiseApiException) ex).matches(OmiseErrorCode.NOT_FOUND)).isTrue());

        assertThatThrownBy(() -> client.deleteCard(STORE_JP_AUTH, "cust_01", "../cards"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cardId");

        server.verify();
    }

    private static String expectedBasicHeader(String secretKey) {
        String raw = secretKey + ":";
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}
