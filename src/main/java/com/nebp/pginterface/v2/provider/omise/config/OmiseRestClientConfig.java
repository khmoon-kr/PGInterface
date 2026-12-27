package com.nebp.pginterface.v2.provider.omise.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.omise.OmiseMasking;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 오미세(Omise) API 호출 전용으로 격리된 {@link RestClient} Bean을 생성하는 Spring 설정 클래스입니다.
 *
 * <p>전역 {@code RestClientCustomizer}를 등록하지 않고 코어 {@link RestClientFactory}를 통해
 * 타임아웃, {@code Omise-Version} 고정 버전 헤더 및 마스킹 로깅 인터셉터를 구성합니다.
 * 스토어별 {@code skey_...} 인증은 요청 시점에 {@link com.nebp.pginterface.v2.core.http.BasicAuth}로 적용됩니다.
 */
@Configuration
@EnableConfigurationProperties(OmiseProperties.class)
public class OmiseRestClientConfig {

    /** 오미세 API 버전 고정 헤더 이름 */
    public static final String OMISE_VERSION_HEADER = "Omise-Version";

    /**
     * 연결·읽기 타임아웃, JSON 미디어 타입, {@code Omise-Version} 기본 헤더 및 오미세 전용 마스킹
     * 인터셉터가 설정된 기반 {@link RestClient} Bean({@code omiseRestClient})을 빌드합니다.
     *
     * @param properties 오미세 연결 설정 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 오미세 전용 {@link RestClient}
     */
    @Bean
    public RestClient omiseRestClient(
            OmiseProperties properties,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.of(
                        "Omise",
                        properties.baseUrl(),
                        properties.connectTimeout(),
                        properties.readTimeout(),
                        OmiseMasking.MASKER
                )
                .withDefaultHeaders(Map.of(OMISE_VERSION_HEADER, properties.apiVersion()));
        return RestClientFactory.createJsonClient(options, customizers);
    }
}
