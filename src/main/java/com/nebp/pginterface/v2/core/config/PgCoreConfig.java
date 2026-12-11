package com.nebp.pginterface.v2.core.config;

import com.nebp.pginterface.v2.core.domain.InMemorySavedPaymentMethodRepository;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodPort;
import com.nebp.pginterface.v2.core.security.AesGcmBillingKeyCrypto;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * PG 코어 계층의 기본 인프라 Bean을 등록하는 Spring 설정 클래스입니다.
 *
 * <p>레거시 설정과의 Bean 충돌을 막기 위해 모든 Bean에 {@code v2*} 명시적 이름을 부여하며,
 * {@code @ConditionalOnMissingBean}을 통해 호스트 애플리케이션이 커스텀 구현체로 대체할 수 있습니다.
 */
@Configuration("v2PgCoreConfig")
public class PgCoreConfig {

    /**
     * 저장 결제수단의 빌링키를 암복호화하는 기본 {@link BillingKeyCrypto} Bean을 생성합니다.
     *
     * @param encryptionKey Base64로 인코딩된 AES 암호화 키 (16/24/32바이트)
     * @return AES-256-GCM 기반 {@link BillingKeyCrypto} 구현체
     */
    @Bean("v2BillingKeyCrypto")
    @ConditionalOnMissingBean(BillingKeyCrypto.class)
    public BillingKeyCrypto billingKeyCrypto(
            @Value("${nebp.pg.v2.security.encryption-key:${nebp.pg.v2.tosspayments.encryption-key:}}")
            String encryptionKey
    ) {
        return new AesGcmBillingKeyCrypto(encryptionKey);
    }

    /**
     * 별도 영속화 Bean이 등록되지 않은 경우 사용할 인메모리 {@link SavedPaymentMethodPort} Bean을 생성합니다.
     *
     * @return {@link InMemorySavedPaymentMethodRepository} 인스턴스
     */
    @Bean("v2SavedPaymentMethodPort")
    @ConditionalOnMissingBean(SavedPaymentMethodPort.class)
    public SavedPaymentMethodPort savedPaymentMethodPort() {
        return new InMemorySavedPaymentMethodRepository();
    }
}
