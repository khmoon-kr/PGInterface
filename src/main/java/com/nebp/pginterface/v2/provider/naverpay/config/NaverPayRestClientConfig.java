package com.nebp.pginterface.v2.provider.naverpay.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.naverpay.NaverPayMasking;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 호스트 애플리케이션의 전역 HTTP 설정에 침투하지 않고 격리된 네이버페이 전용 {@link RestClient}
 * Bean({@code naverPayRestClient})을 구성하는 Spring 설정 클래스입니다.
 *
 * <p>네이버페이는 엔드포인트별로 {@code application/x-www-form-urlencoded; charset=UTF-8}와
 * {@code application/json} 요청 본문을 혼용하고 모든 응답을 JSON으로 반환하므로, 기반 클라이언트는
 * 코어 {@link RestClientFactory#createClient(RestClientOptions, ObjectProvider)}로 구성하고
 * 각 호출 헬퍼에서 엔드포인트 규격에 맞는 {@code Content-Type}을 명시합니다.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(NaverPayProperties.class)
public class NaverPayRestClientConfig {

    /**
     * 네이버페이 전용 타임아웃, 기본 활성 URL, JSON {@code Accept} 헤더 및
     * 민감정보 마스킹 로깅 인터셉터가 적용된 격리 {@link RestClient} Bean을 생성합니다.
     *
     * @param properties 네이버페이 연결·읽기 타임아웃 및 운영/개발 URL 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 {@code naverPayRestClient} 인스턴스
     */
    @Bean
    public RestClient naverPayRestClient(
            NaverPayProperties properties,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.of(
                "NaverPay",
                properties.activeBaseUrl(),
                properties.connectTimeout(),
                properties.readTimeout(),
                NaverPayMasking.MASKER
        );
        return RestClientFactory.createClient(options, customizers);
    }
}

