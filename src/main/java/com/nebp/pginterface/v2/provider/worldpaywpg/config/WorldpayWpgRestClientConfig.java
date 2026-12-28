package com.nebp.pginterface.v2.provider.worldpaywpg.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.worldpaywpg.WorldpayWpgMasking;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML Direct API 호출 전용으로 격리된
 * {@link RestClient} Bean을 생성하는 Spring 설정 클래스입니다.
 *
 * <p>전역 {@code RestClientCustomizer}를 등록하지 않고 코어 {@link RestClientOptions#xml}과
 * {@link RestClientFactory#createClient}를 사용해 {@code text/xml; charset=UTF-8} 미디어 타입,
 * 타임아웃 및 {@link WorldpayWpgMasking#MASKER} 로깅 인터셉터가 격리 설정된 클라이언트를 생성합니다.
 */
@Configuration
@EnableConfigurationProperties(WorldpayWpgProperties.class)
public class WorldpayWpgRestClientConfig {

    /**
     * 연결·읽기 타임아웃, XML 미디어 타입({@code text/xml; charset=UTF-8}) 및 WPG 민감 태그 마스킹
     * 로깅 인터셉터가 설정된 전용 기반 {@link RestClient} Bean({@code worldpayWpgRestClient})을 빌드합니다.
     *
     * @param props 월드페이 WPG 연결 설정 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 월드페이 WPG 전용 {@link RestClient}
     */
    @Bean
    public RestClient worldpayWpgRestClient(
            WorldpayWpgProperties props,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.xml(
                "WorldpayWpg",
                props.activeBaseUrl(),
                props.connectTimeout(),
                props.readTimeout(),
                WorldpayWpgMasking.MASKER
        );
        return RestClientFactory.createClient(options, customizers);
    }
}
