package com.nebp.pginterface.v2.provider.stripe.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.provider.stripe.config.StripeRestClientConfig;
import com.nebp.pginterface.v2.provider.stripe.model.StripeAddressInfo;
import com.nebp.pginterface.v2.provider.stripe.request.StripeCustomerCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentMethodAttachRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeSetupIntentCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.response.StripeCustomerResponse;
import com.nebp.pginterface.v2.provider.stripe.response.StripePaymentMethodResponse;
import com.nebp.pginterface.v2.provider.stripe.response.StripeSetupIntentResponse;
import java.util.Map;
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
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * {@link StripePaymentMethodClient}와 {@link StripeRestClientConfig} 구성을
 * {@code @RestClientTest} + {@link MockRestServiceServer}로 검증하는 HTTP 슬라이스 테스트입니다.
 */
@RestClientTest(StripePaymentMethodClient.class)
@Import(StripeRestClientConfig.class)
@TestPropertySource(properties = {
        "nebp.pg.v2.stripe.base-url=https://api.stripe.com"
})
@ExtendWith(OutputCaptureExtension.class)
class StripePaymentMethodClientTest {

    private static final String RAW_SECRET_KEY = "sk_" + "test_mockBillingKey01";
    private static final BearerAuth STORE_AUTH = BearerAuth.of(RAW_SECRET_KEY);

    @Autowired
    private StripePaymentMethodClient client;

    @Autowired
    private MockRestServiceServer server;

    /**
     * 빌링 고객 생성·조회 및 오프세션 SetupIntent 생성·조회 시 중첩 브래킷 폼 파라미터가 전송되고,
     * {@code seti_..._secret_...} 클라이언트 시크릿이 로그 및 {@code toString()}에서 마스킹되는지 검증합니다.
     */
    @Test
    void setupIntentAndCustomerLifecycleEncodesNestedInvoiceSettingsAndMasksClientSecret(
            CapturedOutput output
    ) {
        String rawSetupSecret = "seti_1QxSetup01_secret_neverLogSetupSecret888";
        String customerJson = """
                {
                  "id": "cus_R99Customer01",
                  "object": "customer",
                  "email": "member@example.com",
                  "name": "Hong Gildong",
                  "invoice_settings": {
                    "default_payment_method": "pm_card_default_01"
                  },
                  "metadata": {
                    "member_id": "M-20261227"
                  }
                }
                """;

        String setupIntentJson = """
                {
                  "id": "seti_1QxSetup01",
                  "object": "setup_intent",
                  "client_secret": "%s",
                  "customer": "cus_R99Customer01",
                  "payment_method": "pm_card_default_01",
                  "status": "succeeded",
                  "usage": "off_session",
                  "payment_method_types": ["card"]
                }
                """.formatted(rawSetupSecret);

        MultiValueMap<String, String> expectedCustomerForm = new LinkedMultiValueMap<>();
        expectedCustomerForm.add("email", "member@example.com");
        expectedCustomerForm.add("name", "Hong Gildong");
        expectedCustomerForm.add("invoice_settings[default_payment_method]", "pm_card_default_01");
        expectedCustomerForm.add("address[country]", "US");
        expectedCustomerForm.add("address[postal_code]", "94103");
        expectedCustomerForm.add("metadata[member_id]", "M-20261227");

        server.expect(requestTo("https://api.stripe.com/v1/customers"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + RAW_SECRET_KEY))
                .andExpect(header("Stripe-Version", "2026-12-16.endive"))
                .andExpect(header("Idempotency-Key", "idem-cus-01"))
                .andExpect(content().formData(expectedCustomerForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(customerJson));

        server.expect(requestTo("https://api.stripe.com/v1/customers/cus_R99Customer01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(customerJson));

        MultiValueMap<String, String> expectedSetupForm = new LinkedMultiValueMap<>();
        expectedSetupForm.add("customer", "cus_R99Customer01");
        expectedSetupForm.add("usage", "off_session");
        expectedSetupForm.add("automatic_payment_methods[enabled]", "true");
        expectedSetupForm.add("metadata[setup_ref]", "SET-01");

        server.expect(requestTo("https://api.stripe.com/v1/setup_intents"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "idem-seti-01"))
                .andExpect(content().formData(expectedSetupForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(setupIntentJson));

        server.expect(requestTo("https://api.stripe.com/v1/setup_intents/seti_1QxSetup01"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(setupIntentJson));

        StripeCustomerResponse createdCustomer = client.createCustomer(
                STORE_AUTH,
                new StripeCustomerCreateRequest(
                        "member@example.com",
                        "Hong Gildong",
                        null,
                        null,
                        null,
                        "pm_card_default_01",
                        new StripeAddressInfo(null, "US", null, null, "94103", null),
                        Map.of("member_id", "M-20261227")
                ),
                "idem-cus-01"
        );
        StripeCustomerResponse fetchedCustomer = client.getCustomer(STORE_AUTH, createdCustomer.id());
        StripeSetupIntentResponse createdSetup = client.createSetupIntent(
                STORE_AUTH,
                StripeSetupIntentCreateRequest.forOffSessionCustomer(
                        createdCustomer.id(), Map.of("setup_ref", "SET-01")),
                "idem-seti-01"
        );
        StripeSetupIntentResponse fetchedSetup = client.getSetupIntent(STORE_AUTH, createdSetup.id());
        server.verify();

        assertThat(fetchedCustomer.invoiceSettings().defaultPaymentMethod()).isEqualTo("pm_card_default_01");
        assertThat(fetchedSetup.status()).isEqualTo("succeeded");
        assertThat(fetchedSetup.clientSecret()).isEqualTo(rawSetupSecret);
        assertThat(fetchedSetup.toString())
                .contains("clientSecret=[MASKED]")
                .doesNotContain(rawSetupSecret);

        assertThat(output.getAll())
                .doesNotContain(RAW_SECRET_KEY)
                .doesNotContain(rawSetupSecret);
    }

    /**
     * PaymentMethod 단건 조회, 고객 연결({@code attach}), 고객 분리({@code detach}) 및 경로 세그먼트
     * 안전성 검증이 공식 엔드포인트와 1:1로 매핑되는지 검증합니다.
     */
    @Test
    void paymentMethodRetrieveAttachAndDetachLifecycleAndPathValidation() {
        String attachedPmJson = """
                {
                  "id": "pm_1QxVisa4242",
                  "object": "payment_method",
                  "type": "card",
                  "customer": "cus_R99Customer01",
                  "card": {
                    "brand": "visa",
                    "country": "US",
                    "exp_month": 12,
                    "exp_year": 2029,
                    "funding": "credit",
                    "last4": "4242",
                    "checks": {
                      "cvc_check": "pass"
                    }
                  }
                }
                """;

        String detachedPmJson = """
                {
                  "id": "pm_1QxVisa4242",
                  "object": "payment_method",
                  "type": "card",
                  "customer": null
                }
                """;

        server.expect(requestTo("https://api.stripe.com/v1/payment_methods/pm_1QxVisa4242"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(attachedPmJson));

        MultiValueMap<String, String> expectedAttachForm = new LinkedMultiValueMap<>();
        expectedAttachForm.add("customer", "cus_R99Customer01");

        server.expect(requestTo("https://api.stripe.com/v1/payment_methods/pm_1QxVisa4242/attach"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "idem-pm-attach-01"))
                .andExpect(content().formData(expectedAttachForm))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(attachedPmJson));

        server.expect(requestTo("https://api.stripe.com/v1/payment_methods/pm_1QxVisa4242/detach"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Idempotency-Key", "idem-pm-detach-01"))
                .andExpect(content().string(""))
                .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(detachedPmJson));

        StripePaymentMethodResponse retrieved = client.getPaymentMethod(STORE_AUTH, "pm_1QxVisa4242");
        StripePaymentMethodResponse attached = client.attachPaymentMethod(
                STORE_AUTH,
                "pm_1QxVisa4242",
                new StripePaymentMethodAttachRequest("cus_R99Customer01"),
                "idem-pm-attach-01"
        );
        StripePaymentMethodResponse detached = client.detachPaymentMethod(
                STORE_AUTH,
                "pm_1QxVisa4242",
                "idem-pm-detach-01"
        );
        server.verify();

        assertThat(retrieved.card().brand()).isEqualTo("visa");
        assertThat(retrieved.card().last4()).isEqualTo("4242");
        assertThat(retrieved.card().checks().cvcCheck()).isEqualTo("pass");
        assertThat(attached.customer()).isEqualTo("cus_R99Customer01");
        assertThat(detached.customer()).isNull();

        assertThatThrownBy(() -> client.getSetupIntent(STORE_AUTH, "../payment_intents"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("setupIntentId");
        assertThatThrownBy(() -> client.getCustomer(STORE_AUTH, "cus_1/.."))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("customerId");
        assertThatThrownBy(() -> client.detachPaymentMethod(STORE_AUTH, "pm_1\\bad", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("paymentMethodId");
    }
}
