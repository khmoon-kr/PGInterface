package com.nebp.pginterface.v2.provider.checkoutcom.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.checkoutcom.CheckoutComMasking;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 체크아웃닷컴(Checkout.com) API 호출 전용으로 격리된 {@link RestClient} Bean을 생성하는
 * Spring 설정 클래스입니다.
 *
 * <p>전역 {@code RestClientCustomizer} Bean을 등록하지 않고 코어 {@link RestClientFactory}에
 * 타임아웃·기본 URL·{@code RestClientCustomizer} 적용 및 마스킹 로깅 인터셉터 구성을 위임합니다.
 * 스토어별 {@code Authorization: Bearer ...} 헤더 및 테넌트 서브도메인 Base URL은 호출 시점에 동적으로 적용됩니다.
 */
@Configuration
@EnableConfigurationProperties(CheckoutComProperties.class)
public class CheckoutComRestClientConfig {

    /**
     * 연결·읽기 타임아웃, JSON 미디어 타입 및 체크아웃닷컴 전용 마스킹 로깅 인터셉터가 설정된
     * 기반 {@link RestClient} Bean({@code checkoutComRestClient})을 빌드합니다.
     *
     * @param properties 체크아웃닷컴 연결 설정 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 체크아웃닷컴 전용 {@link RestClient}
     */
    @Bean
    public RestClient checkoutComRestClient(
            CheckoutComProperties properties,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.of(
                "CheckoutCom",
                properties.activeBaseUrl(),
                properties.connectTimeout(),
                properties.readTimeout(),
                CheckoutComMasking.MASKER
        );
        return RestClientFactory.createJsonClient(options, customizers);
    }
}
