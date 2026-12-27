package com.nebp.pginterface.v2;

import static org.assertj.core.api.Assertions.assertThat;

import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsBillingClient;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsPaymentClient;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsProperties;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsRestClientConfig;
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

    /**
     * {@code secret-key} 프로퍼티 없이도 {@code tossPaymentsRestClient},
     * {@code tossPaymentsPaymentClient}, {@code tossPaymentsBillingClient} Bean이
     * 기본 이름으로 등록되고 공통 URL·타임아웃(60초)이 올바르게 바인딩되는지 검증합니다.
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
}
