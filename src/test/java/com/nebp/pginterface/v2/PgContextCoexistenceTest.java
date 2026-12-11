package com.nebp.pginterface.v2;

import static org.assertj.core.api.Assertions.assertThat;

import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodPort;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import com.nebp.pginterface.v2.provider.tosspayments.adapter.TossPaymentsAdapter;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsClient;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

/**
 * 사내 레거시 Bean({@code tossPaymentsClient}, {@code tossPaymentsAdapter})과
 * 신규 v2 Bean({@code v2*})이 동일 Spring 애플리케이션 컨텍스트에서 충돌 없이 공존하며
 * 설정 프로퍼티 마스킹이 정상 동작하는지 검증하는 통합 테스트입니다.
 */
@SpringBootTest(classes = {
        TestPgInterfaceApplication.class,
        PgContextCoexistenceTest.SimulatedLegacyBeansConfig.class
})
class PgContextCoexistenceTest {

    /**
     * 레거시 Bean 이름 점유 상황을 모사하기 위한 테스트 전용 설정 클래스입니다.
     */
    @TestConfiguration
    static class SimulatedLegacyBeansConfig {

        /**
         * 레거시 {@code tossPaymentsClient} 이름의 더미 Bean을 등록합니다.
         *
         * @return 레거시 클라이언트 더미 객체
         */
        @Bean("tossPaymentsClient")
        Object legacyTossPaymentsClient() {
            return new Object();
        }

        /**
         * 레거시 {@code tossPaymentsAdapter} 이름의 더미 Bean을 등록합니다.
         *
         * @return 레거시 어댑터 더미 객체
         */
        @Bean("tossPaymentsAdapter")
        Object legacyTossPaymentsAdapter() {
            return new Object();
        }
    }

    @Autowired
    private ApplicationContext context;

    @Autowired
    private TossPaymentsProperties properties;

    /**
     * 레거시 Bean과 v2 Bean들이 동시에 컨텍스트에 등록되고 기본 프로퍼티 바인딩 및
     * {@code toString()} 마스킹이 올바르게 적용되는지 검증합니다.
     */
    @Test
    void v2BeansCoexistWithoutCollidingWithLegacyBeanNames() {
        assertThat(context.containsBean("tossPaymentsClient")).isTrue();
        assertThat(context.containsBean("tossPaymentsAdapter")).isTrue();

        assertThat(context.getBean("v2TossPaymentsRestClient", RestClient.class)).isNotNull();
        assertThat(context.getBean("v2TossPaymentsClient", TossPaymentsClient.class)).isNotNull();
        assertThat(context.getBean("v2TossPaymentsAdapter", TossPaymentsAdapter.class)).isNotNull();
        assertThat(context.getBean("v2BillingKeyCrypto", BillingKeyCrypto.class)).isNotNull();
        assertThat(context.getBean("v2SavedPaymentMethodPort", SavedPaymentMethodPort.class)).isNotNull();

        assertThat(properties.baseUrl()).isEqualTo("https://api.tosspayments.com");
        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(20));
        assertThat(properties.toString())
                .doesNotContain(properties.secretKey())
                .contains("secretKey=[MASKED]")
                .contains("encryptionKey=[MASKED]");
    }
}
