package com.ebp.pginterface;

import static org.assertj.core.api.Assertions.assertThat;

import com.ebp.pginterface.tosspayments.adapter.TossPaymentsAdapter;
import com.ebp.pginterface.tosspayments.client.TossPaymentsClient;
import com.ebp.pginterface.tosspayments.config.TossPaymentsProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class PgInterfaceApplicationTests {

    @Autowired
    private TossPaymentsProperties properties;

    @Autowired
    private TossPaymentsClient client;

    @Autowired
    private TossPaymentsAdapter adapter;

    @Test
    void contextLoadsAndBindsPropertiesWithMaskedToString() {
        assertThat(client).isNotNull();
        assertThat(adapter).isNotNull();
        assertThat(properties.baseUrl()).isEqualTo("https://api.tosspayments.com");
        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(20));
        assertThat(properties.toString())
                .doesNotContain(properties.secretKey())
                .contains("secretKey=[MASKED]")
                .contains("encryptionKey=[MASKED]");
    }
}
