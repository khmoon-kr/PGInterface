package com.nebp.pginterface.v2.core.config;

import com.nebp.pginterface.v2.core.domain.InMemorySavedPaymentMethodRepository;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodPort;
import com.nebp.pginterface.v2.core.security.AesGcmBillingKeyCrypto;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration("v2PgCoreConfig")
public class V2PgCoreConfig {

    @Bean("v2BillingKeyCrypto")
    @ConditionalOnMissingBean(BillingKeyCrypto.class)
    public BillingKeyCrypto v2BillingKeyCrypto(
            @Value("${nebp.pg.v2.security.encryption-key:${nebp.pg.v2.tosspayments.encryption-key:}}")
            String encryptionKey
    ) {
        return new AesGcmBillingKeyCrypto(encryptionKey);
    }

    @Bean("v2SavedPaymentMethodPort")
    @ConditionalOnMissingBean(SavedPaymentMethodPort.class)
    public SavedPaymentMethodPort v2SavedPaymentMethodPort() {
        return new InMemorySavedPaymentMethodRepository();
    }
}
