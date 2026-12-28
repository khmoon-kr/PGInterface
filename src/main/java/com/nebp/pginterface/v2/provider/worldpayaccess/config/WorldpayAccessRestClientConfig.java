package com.nebp.pginterface.v2.provider.worldpayaccess.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.worldpayaccess.WorldpayAccessMasking;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 월드페이 엑세스(Worldpay Access) API 호출 전용으로 격리된 {@link RestClient} Bean을 생성하는
 * Spring 설정 클래스입니다.
 *
 * <p>전역 {@code RestClientCustomizer}를 등록하지 않고 코어 {@link RestClientFactory}를 통해
 * 타임아웃, 기본 URL, {@code WP-Api-Version} 기본 헤더 및 {@link WorldpayAccessMasking#MASKER}
 * 로깅 인터셉터를 격리 구성합니다. 스토어별 {@code Authorization} 헤더는 요청마다
 * {@link com.nebp.pginterface.v2.core.http.BasicAuth}로 동적 적용됩니다.
 */
@Configuration
@EnableConfigurationProperties(WorldpayAccessProperties.class)
public class WorldpayAccessRestClientConfig {

    /** 월드페이 엑세스 API 버전 요청 헤더 이름 */
    public static final String WP_API_VERSION_HEADER = "WP-Api-Version";

    /**
     * 연결·읽기 타임아웃, JSON 미디어 타입, {@code WP-Api-Version} 헤더 및 마스킹 로깅 인터셉터가 설정된
     * 월드페이 엑세스 전용 기반 {@link RestClient} Bean({@code worldpayAccessRestClient})을 빌드합니다.
     *
     * @param props 월드페이 엑세스 연결 설정 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 월드페이 엑세스 전용 {@link RestClient}
     */
    @Bean
    public RestClient worldpayAccessRestClient(
            WorldpayAccessProperties props,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.of(
                "WorldpayAccess",
                props.activeBaseUrl(),
                props.connectTimeout(),
                props.readTimeout(),
                WorldpayAccessMasking.MASKER
        ).withDefaultHeaders(Map.of(WP_API_VERSION_HEADER, props.apiVersion()));
        return RestClientFactory.createJsonClient(options, customizers);
    }
}
