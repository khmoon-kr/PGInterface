package com.nebp.pginterface.v2;

import static org.assertj.core.api.Assertions.assertThat;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.provider.checkoutcom.client.CheckoutComPaymentClient;
import com.nebp.pginterface.v2.provider.checkoutcom.client.CheckoutComSessionClient;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComProperties;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComRestClientConfig;
import com.nebp.pginterface.v2.provider.naverpay.client.NaverPayPaymentClient;
import com.nebp.pginterface.v2.provider.naverpay.client.NaverPayRecurrentClient;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayProperties;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayRestClientConfig;
import com.nebp.pginterface.v2.provider.omise.client.OmiseChargeClient;
import com.nebp.pginterface.v2.provider.omise.client.OmiseCustomerClient;
import com.nebp.pginterface.v2.provider.omise.config.OmiseProperties;
import com.nebp.pginterface.v2.provider.omise.config.OmiseRestClientConfig;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalAuthClient;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalOrderClient;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalPaymentClient;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalVaultClient;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalProperties;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalRestClientConfig;
import com.nebp.pginterface.v2.provider.stripe.client.StripePaymentIntentClient;
import com.nebp.pginterface.v2.provider.stripe.client.StripePaymentMethodClient;
import com.nebp.pginterface.v2.provider.stripe.config.StripeProperties;
import com.nebp.pginterface.v2.provider.stripe.config.StripeRestClientConfig;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsBillingClient;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsPaymentClient;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsProperties;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsRestClientConfig;
import com.nebp.pginterface.v2.provider.worldpayaccess.client.WorldpayAccessManagementClient;
import com.nebp.pginterface.v2.provider.worldpayaccess.client.WorldpayAccessPaymentClient;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessRestClientConfig;
import com.nebp.pginterface.v2.provider.worldpaywpg.client.WorldpayWpgModificationClient;
import com.nebp.pginterface.v2.provider.worldpaywpg.client.WorldpayWpgPaymentClient;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgProperties;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgRestClientConfig;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.web.client.RestClient;

/**
 * 라이브러리의 Spring Bean이 기본 Bean 이름으로 정상 등록되고 고정 시크릿 키 설정 없이도
 * 공통 프로퍼티 바인딩과 컨텍스트 기동이 정상 동작하는지 검증하는 통합 테스트입니다.
 */
@SpringBootTest(classes = TestPgInterfaceApplication.class)
class PgContextBindingTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private TossPaymentsProperties properties;

    @Autowired
    private WorldpayAccessProperties worldpayAccessProperties;

    @Autowired
    private WorldpayWpgProperties worldpayWpgProperties;

    @Autowired
    private CheckoutComProperties checkoutComProperties;

    @Autowired
    private OmiseProperties omiseProperties;

    @Autowired
    private StripeProperties stripeProperties;

    @Autowired
    private NaverPayProperties naverPayProperties;

    @Autowired
    private PayPalProperties payPalProperties;

    /**
     * 고정 인증 키 프로퍼티 없이도 각 프로바이더의 {@link RestClient} 및 클라이언트 Bean이
     * 기본 이름으로 등록되고 공통 URL·샌드박스 URL·활성 환경·버전·타임아웃이 올바르게 바인딩되는지 검증합니다.
     */
    @Test
    void contextRegistersDefaultNamedBeansAndBindsPropertiesWithoutSecretKey() {
        assertThat(context.getBean("tossPaymentsRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("tossPaymentsPaymentClient", TossPaymentsPaymentClient.class)).isNotNull();
        assertThat(context.getBean("tossPaymentsBillingClient", TossPaymentsBillingClient.class)).isNotNull();
        assertThat(context.containsBean("tossPaymentsClient")).isFalse();

        assertThat(properties.baseUrl()).isEqualTo("https://api.tosspayments.com");
        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(60));

        assertThat(context.getBean("worldpayAccessRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("worldpayAccessPaymentClient", WorldpayAccessPaymentClient.class)).isNotNull();
        assertThat(context.getBean("worldpayAccessManagementClient", WorldpayAccessManagementClient.class)).isNotNull();

        assertThat(worldpayAccessProperties.baseUrl()).isEqualTo(WorldpayAccessProperties.DEFAULT_BASE_URL);
        assertThat(worldpayAccessProperties.sandboxBaseUrl()).isEqualTo(WorldpayAccessProperties.TRY_BASE_URL);
        assertThat(worldpayAccessProperties.environment()).isEqualTo(EndpointEnvironment.LIVE);
        assertThat(worldpayAccessProperties.activeBaseUrl()).isEqualTo(WorldpayAccessProperties.DEFAULT_BASE_URL);
        assertThat(worldpayAccessProperties.resolveBaseUrl(EndpointEnvironment.SANDBOX))
                .isEqualTo(WorldpayAccessProperties.TRY_BASE_URL);
        assertThat(worldpayAccessProperties.apiVersion()).isEqualTo(WorldpayAccessProperties.DEFAULT_API_VERSION);
        assertThat(worldpayAccessProperties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(worldpayAccessProperties.readTimeout()).isEqualTo(Duration.ofSeconds(30));

        assertThat(context.getBean("worldpayWpgRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("worldpayWpgPaymentClient", WorldpayWpgPaymentClient.class)).isNotNull();
        assertThat(context.getBean("worldpayWpgModificationClient", WorldpayWpgModificationClient.class)).isNotNull();

        assertThat(worldpayWpgProperties.baseUrl()).isEqualTo(WorldpayWpgProperties.DEFAULT_BASE_URL);
        assertThat(worldpayWpgProperties.sandboxBaseUrl()).isEqualTo(WorldpayWpgProperties.TEST_BASE_URL);
        assertThat(worldpayWpgProperties.environment()).isEqualTo(EndpointEnvironment.LIVE);
        assertThat(worldpayWpgProperties.activeBaseUrl()).isEqualTo(WorldpayWpgProperties.DEFAULT_BASE_URL);
        assertThat(worldpayWpgProperties.resolveBaseUrl(EndpointEnvironment.SANDBOX))
                .isEqualTo(WorldpayWpgProperties.TEST_BASE_URL);
        assertThat(worldpayWpgProperties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(worldpayWpgProperties.readTimeout()).isEqualTo(Duration.ofSeconds(30));

        assertThat(context.getBean("checkoutComRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("checkoutComSessionClient", CheckoutComSessionClient.class)).isNotNull();
        assertThat(context.getBean("checkoutComPaymentClient", CheckoutComPaymentClient.class)).isNotNull();

        assertThat(checkoutComProperties.baseUrl()).isEqualTo(CheckoutComProperties.DEFAULT_BASE_URL);
        assertThat(checkoutComProperties.sandboxBaseUrl()).isEqualTo(CheckoutComProperties.SANDBOX_BASE_URL);
        assertThat(checkoutComProperties.environment()).isEqualTo(EndpointEnvironment.LIVE);
        assertThat(checkoutComProperties.activeBaseUrl()).isEqualTo(CheckoutComProperties.DEFAULT_BASE_URL);
        assertThat(checkoutComProperties.resolveBaseUrl(EndpointEnvironment.SANDBOX))
                .isEqualTo(CheckoutComProperties.SANDBOX_BASE_URL);
        assertThat(checkoutComProperties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(checkoutComProperties.readTimeout()).isEqualTo(Duration.ofSeconds(30));

        assertThat(context.getBean("omiseRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("omiseChargeClient", OmiseChargeClient.class)).isNotNull();
        assertThat(context.getBean("omiseCustomerClient", OmiseCustomerClient.class)).isNotNull();

        assertThat(omiseProperties.baseUrl()).isEqualTo(OmiseProperties.DEFAULT_BASE_URL);
        assertThat(omiseProperties.apiVersion()).isEqualTo(OmiseProperties.DEFAULT_API_VERSION);
        assertThat(omiseProperties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(omiseProperties.readTimeout()).isEqualTo(Duration.ofSeconds(30));

        assertThat(context.getBean("stripeRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("stripePaymentIntentClient", StripePaymentIntentClient.class)).isNotNull();
        assertThat(context.getBean("stripePaymentMethodClient", StripePaymentMethodClient.class)).isNotNull();

        assertThat(stripeProperties.baseUrl()).isEqualTo(StripeProperties.DEFAULT_BASE_URL);
        assertThat(stripeProperties.apiVersion()).isEqualTo(StripeProperties.DEFAULT_API_VERSION);
        assertThat(stripeProperties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(stripeProperties.readTimeout()).isEqualTo(Duration.ofSeconds(30));

        assertThat(context.getBean("naverPayRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("naverPayPaymentClient", NaverPayPaymentClient.class)).isNotNull();
        assertThat(context.getBean("naverPayRecurrentClient", NaverPayRecurrentClient.class)).isNotNull();

        assertThat(naverPayProperties.baseUrl()).isEqualTo(NaverPayProperties.DEFAULT_BASE_URL);
        assertThat(naverPayProperties.sandboxBaseUrl()).isEqualTo(NaverPayProperties.SANDBOX_BASE_URL);
        assertThat(naverPayProperties.environment()).isEqualTo(EndpointEnvironment.LIVE);
        assertThat(naverPayProperties.partnerPrefix()).isEqualTo(NaverPayProperties.DEFAULT_PARTNER_PREFIX);
        assertThat(naverPayProperties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(naverPayProperties.readTimeout()).isEqualTo(Duration.ofSeconds(60));

        assertThat(context.getBean("payPalRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("payPalAuthClient", PayPalAuthClient.class)).isNotNull();
        assertThat(context.getBean("payPalOrderClient", PayPalOrderClient.class)).isNotNull();
        assertThat(context.getBean("payPalPaymentClient", PayPalPaymentClient.class)).isNotNull();
        assertThat(context.getBean("payPalVaultClient", PayPalVaultClient.class)).isNotNull();

        assertThat(payPalProperties.baseUrl()).isEqualTo(PayPalProperties.DEFAULT_BASE_URL);
        assertThat(payPalProperties.sandboxBaseUrl()).isEqualTo(PayPalProperties.SANDBOX_BASE_URL);
        assertThat(payPalProperties.environment()).isEqualTo(EndpointEnvironment.LIVE);
        assertThat(payPalProperties.preferRepresentation()).isEqualTo(PayPalProperties.DEFAULT_PREFER_REPRESENTATION);
        assertThat(payPalProperties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(payPalProperties.readTimeout()).isEqualTo(Duration.ofSeconds(30));
    }

    /**
     * 운영/샌드박스 엔드포인트가 분리된 프로바이더(Worldpay Access, Worldpay WPG, Checkout.com, Naver Pay, PayPal)에서
     * {@code environment=sandbox} 설정만으로 기본 활성 URL이 각 샌드박스 URL로 전환되는지 검증합니다.
     */
    @Test
    void bindsSandboxEnvironmentPropertyForUrlSeparatedProviders() {
        new ApplicationContextRunner()
                .withUserConfiguration(
                        WorldpayAccessRestClientConfig.class,
                        WorldpayWpgRestClientConfig.class,
                        CheckoutComRestClientConfig.class,
                        NaverPayRestClientConfig.class,
                        PayPalRestClientConfig.class
                )
                .withPropertyValues(
                        "nebp.pg.v2.worldpayaccess.environment=SANDBOX",
                        "nebp.pg.v2.worldpaywpg.environment=sandbox",
                        "nebp.pg.v2.checkoutcom.environment=SANDBOX",
                        "nebp.pg.v2.naverpay.environment=SANDBOX",
                        "nebp.pg.v2.paypal.environment=SANDBOX"
                )
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    WorldpayAccessProperties wpAccess = runnerContext.getBean(WorldpayAccessProperties.class);
                    assertThat(wpAccess.environment()).isEqualTo(EndpointEnvironment.SANDBOX);
                    assertThat(wpAccess.activeBaseUrl()).isEqualTo("https://try.access.worldpay.com");
                    assertThat(wpAccess.liveBaseUrl()).isEqualTo("https://access.worldpay.com");

                    WorldpayWpgProperties wpWpg = runnerContext.getBean(WorldpayWpgProperties.class);
                    assertThat(wpWpg.environment()).isEqualTo(EndpointEnvironment.SANDBOX);
                    assertThat(wpWpg.activeBaseUrl()).isEqualTo("https://secure-test.worldpay.com");
                    assertThat(wpWpg.liveBaseUrl()).isEqualTo("https://secure.worldpay.com");

                    CheckoutComProperties cko = runnerContext.getBean(CheckoutComProperties.class);
                    assertThat(cko.environment()).isEqualTo(EndpointEnvironment.SANDBOX);
                    assertThat(cko.activeBaseUrl()).isEqualTo("https://api.sandbox.checkout.com");
                    assertThat(cko.liveBaseUrl()).isEqualTo("https://api.checkout.com");

                    NaverPayProperties npay = runnerContext.getBean(NaverPayProperties.class);
                    assertThat(npay.environment()).isEqualTo(EndpointEnvironment.SANDBOX);
                    assertThat(npay.activeBaseUrl()).isEqualTo("https://dev-pay.paygate.naver.com");
                    assertThat(npay.liveBaseUrl()).isEqualTo("https://pay.paygate.naver.com");

                    PayPalProperties paypal = runnerContext.getBean(PayPalProperties.class);
                    assertThat(paypal.environment()).isEqualTo(EndpointEnvironment.SANDBOX);
                    assertThat(paypal.activeBaseUrl()).isEqualTo("https://api-m.sandbox.paypal.com");
                    assertThat(paypal.liveBaseUrl()).isEqualTo("https://api-m.paypal.com");
                });
    }

    /**
     * 호스트 앱에 {@code nebp.pg.v2.tosspayments.*} 설정 자체가 전혀 없더라도
     * {@link TossPaymentsRestClientConfig}와 {@link TossPaymentsProperties}가 기본값(읽기 타임아웃 60초)으로
     * 정상 기동되는지 검증합니다.
     */
    @Test
    void tossPaymentsRestClientConfigStartsWithoutAnyTossPaymentsYamlProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(TossPaymentsRestClientConfig.class)
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    assertThat(runnerContext).hasSingleBean(RestClient.class);
                    assertThat(runnerContext).hasBean("tossPaymentsRestClient");
                    TossPaymentsProperties bound = runnerContext.getBean(TossPaymentsProperties.class);
                    assertThat(bound.baseUrl()).isEqualTo(TossPaymentsProperties.DEFAULT_BASE_URL);
                    assertThat(bound.connectTimeout()).isEqualTo(TossPaymentsProperties.DEFAULT_CONNECT_TIMEOUT);
                    assertThat(bound.readTimeout()).isEqualTo(Duration.ofSeconds(60));
                });
    }

    /**
     * 호스트 앱에 {@code nebp.pg.v2.worldpayaccess.*} 설정이 전혀 없더라도
     * {@link WorldpayAccessRestClientConfig}와 {@link WorldpayAccessProperties}가 기본값
     * ({@code https://access.worldpay.com}, {@code 2024-06-01}, 5초/30초)으로 정상 기동되는지 검증합니다.
     */
    @Test
    void worldpayAccessRestClientConfigStartsWithoutAnyWorldpayAccessYamlProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(WorldpayAccessRestClientConfig.class)
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    assertThat(runnerContext).hasSingleBean(RestClient.class);
                    assertThat(runnerContext).hasBean("worldpayAccessRestClient");
                    WorldpayAccessProperties bound = runnerContext.getBean(WorldpayAccessProperties.class);
                    assertThat(bound.baseUrl()).isEqualTo(WorldpayAccessProperties.DEFAULT_BASE_URL);
                    assertThat(bound.sandboxBaseUrl()).isEqualTo(WorldpayAccessProperties.TRY_BASE_URL);
                    assertThat(bound.environment()).isEqualTo(EndpointEnvironment.LIVE);
                    assertThat(bound.apiVersion()).isEqualTo("2024-06-01");
                    assertThat(bound.connectTimeout()).isEqualTo(WorldpayAccessProperties.DEFAULT_CONNECT_TIMEOUT);
                    assertThat(bound.readTimeout()).isEqualTo(WorldpayAccessProperties.DEFAULT_READ_TIMEOUT);
                });
    }

    /**
     * 호스트 앱에 {@code nebp.pg.v2.worldpaywpg.*} 설정이 전혀 없더라도
     * {@link WorldpayWpgRestClientConfig}와 {@link WorldpayWpgProperties}가 기본값
     * ({@code https://secure.worldpay.com}, 5초/30초)으로 정상 기동되는지 검증합니다.
     */
    @Test
    void worldpayWpgRestClientConfigStartsWithoutAnyWorldpayWpgYamlProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(WorldpayWpgRestClientConfig.class)
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    assertThat(runnerContext).hasSingleBean(RestClient.class);
                    assertThat(runnerContext).hasBean("worldpayWpgRestClient");
                    WorldpayWpgProperties bound = runnerContext.getBean(WorldpayWpgProperties.class);
                    assertThat(bound.baseUrl()).isEqualTo(WorldpayWpgProperties.DEFAULT_BASE_URL);
                    assertThat(bound.sandboxBaseUrl()).isEqualTo(WorldpayWpgProperties.TEST_BASE_URL);
                    assertThat(bound.environment()).isEqualTo(EndpointEnvironment.LIVE);
                    assertThat(bound.connectTimeout()).isEqualTo(WorldpayWpgProperties.DEFAULT_CONNECT_TIMEOUT);
                    assertThat(bound.readTimeout()).isEqualTo(WorldpayWpgProperties.DEFAULT_READ_TIMEOUT);
                });
    }

    /**
     * 호스트 앱에 {@code nebp.pg.v2.checkoutcom.*} 설정이 전혀 없더라도
     * {@link CheckoutComRestClientConfig}와 {@link CheckoutComProperties}가 기본값
     * ({@code https://api.checkout.com}, 5초/30초)으로 정상 기동되는지 검증합니다.
     */
    @Test
    void checkoutComRestClientConfigStartsWithoutAnyCheckoutComYamlProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(CheckoutComRestClientConfig.class)
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    assertThat(runnerContext).hasSingleBean(RestClient.class);
                    assertThat(runnerContext).hasBean("checkoutComRestClient");
                    CheckoutComProperties bound = runnerContext.getBean(CheckoutComProperties.class);
                    assertThat(bound.baseUrl()).isEqualTo(CheckoutComProperties.DEFAULT_BASE_URL);
                    assertThat(bound.sandboxBaseUrl()).isEqualTo(CheckoutComProperties.SANDBOX_BASE_URL);
                    assertThat(bound.environment()).isEqualTo(EndpointEnvironment.LIVE);
                    assertThat(bound.connectTimeout()).isEqualTo(CheckoutComProperties.DEFAULT_CONNECT_TIMEOUT);
                    assertThat(bound.readTimeout()).isEqualTo(CheckoutComProperties.DEFAULT_READ_TIMEOUT);
                });
    }

    /**
     * 호스트 앱에 {@code nebp.pg.v2.omise.*} 설정이 전혀 없더라도
     * {@link OmiseRestClientConfig}와 {@link OmiseProperties}가 기본값
     * ({@code https://api.omise.co}, {@code 2019-05-29}, 5초/30초)으로 정상 기동되는지 검증합니다.
     */
    @Test
    void omiseRestClientConfigStartsWithoutAnyOmiseYamlProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(OmiseRestClientConfig.class)
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    assertThat(runnerContext).hasSingleBean(RestClient.class);
                    assertThat(runnerContext).hasBean("omiseRestClient");
                    OmiseProperties bound = runnerContext.getBean(OmiseProperties.class);
                    assertThat(bound.baseUrl()).isEqualTo(OmiseProperties.DEFAULT_BASE_URL);
                    assertThat(bound.apiVersion()).isEqualTo("2019-05-29");
                    assertThat(bound.connectTimeout()).isEqualTo(OmiseProperties.DEFAULT_CONNECT_TIMEOUT);
                    assertThat(bound.readTimeout()).isEqualTo(OmiseProperties.DEFAULT_READ_TIMEOUT);
                });
    }

    /**
     * 호스트 앱에 {@code nebp.pg.v2.stripe.*} 설정이 전혀 없더라도
     * {@link StripeRestClientConfig}와 {@link StripeProperties}가 기본값
     * ({@code https://api.stripe.com}, {@code 2026-12-16.endive}, 5초/30초)으로 정상 기동되는지 검증합니다.
     */
    @Test
    void stripeRestClientConfigStartsWithoutAnyStripeYamlProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(StripeRestClientConfig.class)
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    assertThat(runnerContext).hasSingleBean(RestClient.class);
                    assertThat(runnerContext).hasBean("stripeRestClient");
                    StripeProperties bound = runnerContext.getBean(StripeProperties.class);
                    assertThat(bound.baseUrl()).isEqualTo(StripeProperties.DEFAULT_BASE_URL);
                    assertThat(bound.apiVersion()).isEqualTo("2026-12-16.endive");
                    assertThat(bound.connectTimeout()).isEqualTo(StripeProperties.DEFAULT_CONNECT_TIMEOUT);
                    assertThat(bound.readTimeout()).isEqualTo(StripeProperties.DEFAULT_READ_TIMEOUT);
                });
    }

    /**
     * 호스트 앱에 {@code nebp.pg.v2.naverpay.*} 설정이 전혀 없더라도
     * {@link NaverPayRestClientConfig}와 {@link NaverPayProperties}가 기본값
     * ({@code https://pay.paygate.naver.com}, {@code naverpay-partner}, 5초/60초)으로 정상 기동되는지 검증합니다.
     */
    @Test
    void naverPayRestClientConfigStartsWithoutAnyNaverPayYamlProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(NaverPayRestClientConfig.class)
                .run(runnerContext -> {
                    assertThat(runnerContext).hasNotFailed();
                    assertThat(runnerContext).hasSingleBean(RestClient.class);
                    assertThat(runnerContext).hasBean("naverPayRestClient");
                    NaverPayProperties bound = runnerContext.getBean(NaverPayProperties.class);
                    assertThat(bound.baseUrl()).isEqualTo(NaverPayProperties.DEFAULT_BASE_URL);
                    assertThat(bound.sandboxBaseUrl()).isEqualTo(NaverPayProperties.SANDBOX_BASE_URL);
                    assertThat(bound.environment()).isEqualTo(EndpointEnvironment.LIVE);
                    assertThat(bound.partnerPrefix()).isEqualTo(NaverPayProperties.DEFAULT_PARTNER_PREFIX);
                    assertThat(bound.connectTimeout()).isEqualTo(NaverPayProperties.DEFAULT_CONNECT_TIMEOUT);
                    assertThat(bound.readTimeout()).isEqualTo(Duration.ofSeconds(60));
                });
    }
}
