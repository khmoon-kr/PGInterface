package com.nebp.pginterface.v2.provider.paypal.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.paypal.PayPalMasking;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 호스트 애플리케이션의 전역 HTTP 설정에 침투하지 않고 격리된 페이팔(PayPal) 전용
 * {@link RestClient} Bean({@code payPalRestClient})을 구성하는 Spring 설정 클래스입니다.
 *
 * <p>Orders v2·Payments v2 쓰기 엔드포인트에서도 수수료 내역과 전체 리소스 필드를 수신하도록
 * {@code Prefer: return=representation} 기본 헤더와 {@link PayPalMasking#MASKER} 로깅 인터셉터를 적용합니다.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PayPalProperties.class)
public class PayPalRestClientConfig {

    /**
     * 페이팔 전용 타임아웃, 기본 활성 URL, {@code Prefer} 기본 헤더 및 민감정보 마스킹 로깅 인터셉터가
     * 설정된 격리 {@link RestClient} Bean({@code payPalRestClient})을 생성합니다.
     *
     * @param properties 페이팔 연결·읽기 타임아웃 및 운영/샌드박스 URL 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 페이팔 전용 {@link RestClient}
     */
    @Bean
    public RestClient payPalRestClient(
            PayPalProperties properties,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.of(
                        "PayPal",
                        properties.activeBaseUrl(),
                        properties.connectTimeout(),
                        properties.readTimeout(),
                        PayPalMasking.MASKER
                )
                .withDefaultHeaders(Map.of(PayPalAuth.PREFER_HEADER, properties.preferRepresentation()));
        return RestClientFactory.createClient(options, customizers);
    }
}
