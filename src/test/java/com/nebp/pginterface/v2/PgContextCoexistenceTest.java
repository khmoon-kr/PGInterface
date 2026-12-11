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

@SpringBootTest(classes = {
        TestPgInterfaceApplication.class,
        PgContextCoexistenceTest.SimulatedLegacyBeansConfig.class
})
class PgContextCoexistenceTest {

    @TestConfiguration
    static class SimulatedLegacyBeansConfig {

        @Bean("tossPaymentsClient")
        Object legacyTossPaymentsClient() {
            return new Object();
        }

        @Bean("tossPaymentsAdapter")
        Object legacyTossPaymentsAdapter() {
            return new Object();
        }
    }

    @Autowired
    private ApplicationContext context;

    @Autowired
    private TossPaymentsProperties properties;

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
