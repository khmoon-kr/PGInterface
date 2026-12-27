package com.nebp.pginterface.v2.provider.tosspayments.config;

import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.tosspayments.TossPaymentsMasking;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 토스페이먼츠 API 호출 전용으로 격리된 {@link RestClient} Bean을 생성하는 Spring 설정 클래스입니다.
 *
 * <p>전역 {@code RestClientCustomizer} Bean을 등록하지 않고 코어 {@link RestClientFactory}에
 * 타임아웃·기본 URL·{@code RestClientCustomizer} 적용 및 마스킹 로깅 인터셉터 구성을 위임해
 * 호스트 애플리케이션의 다른 HTTP 클라이언트 설정을 침범하지 않습니다. 스토어별 {@code Authorization}
 * 헤더는 요청 시점에 {@link com.nebp.pginterface.v2.core.http.BasicAuth}로 동적 적용됩니다.
 */
@Configuration
@EnableConfigurationProperties(TossPaymentsProperties.class)
public class TossPaymentsRestClientConfig {

    /**
     * 연결·읽기 타임아웃, JSON 미디어 타입 및 토스페이먼츠 마스킹 로깅 인터셉터가 설정된
     * 토스페이먼츠 전용 기반 {@link RestClient} Bean({@code tossPaymentsRestClient})을 빌드합니다.
     *
     * @param props 토스페이먼츠 연결 설정 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 토스페이먼츠 전용 {@link RestClient}
     */
    @Bean
    public RestClient tossPaymentsRestClient(
            TossPaymentsProperties props,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.of(
                "TossPayments",
                props.baseUrl(),
                props.connectTimeout(),
                props.readTimeout(),
                TossPaymentsMasking.MASKER
        );
        return RestClientFactory.createJsonClient(options, customizers);
    }
}
