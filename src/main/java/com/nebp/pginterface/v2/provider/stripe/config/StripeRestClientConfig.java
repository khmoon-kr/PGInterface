package com.nebp.pginterface.v2.provider.stripe.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.stripe.StripeMasking;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 스트라이프(Stripe) API 호출 전용으로 격리된 {@link RestClient} Bean을 생성하는 Spring 설정 클래스입니다.
 *
 * <p>전역 {@code RestClientCustomizer}를 등록하지 않고 코어 {@link RestClientFactory}와
 * {@link RestClientOptions#formUrlEncoded}를 통해 {@code application/x-www-form-urlencoded; charset=UTF-8} 요청,
 * {@code application/json} 응답, {@code Stripe-Version} 고정 버전 헤더 및 마스킹 로깅 인터셉터를 구성합니다.
 */
@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class StripeRestClientConfig {

    /** 스트라이프 API 버전 고정 헤더 이름 */
    public static final String STRIPE_VERSION_HEADER = "Stripe-Version";

    /**
     * 연결·읽기 타임아웃, Form-UrlEncoded 요청 / JSON 응답 미디어 타입, {@code Stripe-Version} 기본 헤더 및
     * 스트라이프 전용 마스킹 인터셉터가 설정된 기반 {@link RestClient} Bean({@code stripeRestClient})을 빌드합니다.
     *
     * @param properties 스트라이프 연결 설정 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 스트라이프 전용 {@link RestClient}
     */
    @Bean
    public RestClient stripeRestClient(
            StripeProperties properties,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.formUrlEncoded(
                        "Stripe",
                        properties.baseUrl(),
                        properties.connectTimeout(),
                        properties.readTimeout(),
                        StripeMasking.MASKER
                )
                .withDefaultHeaders(Map.of(STRIPE_VERSION_HEADER, properties.apiVersion()));
        return RestClientFactory.createClient(options, customizers);
    }
}
