package com.nebp.pginterface.v2.provider.tosspayments.config;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 토스페이먼츠 API 호출 전용으로 격리된 {@link RestClient} Bean을 생성하는 Spring 설정 클래스입니다.
 *
 * <p>전역 {@code RestClientCustomizer} Bean을 등록하지 않아 호스트 애플리케이션의 다른 HTTP 클라이언트 설정을
 * 침범하지 않으며, 테스트용 커스터마이저({@code @RestClientTest})는 기본 URL·인증 헤더 지정 전에만
 * 적용해 인증 정보 덮어쓰기를 차단합니다.
 */
@Configuration("v2TossPaymentsRestClientConfig")
@EnableConfigurationProperties(TossPaymentsProperties.class)
public class TossPaymentsRestClientConfig {

    /**
     * 연결·읽기 타임아웃, Basic 인증 헤더, JSON 미디어 타입 및 민감정보 마스킹 로깅 인터셉터가 설정된
     * 토스페이먼츠 전용 {@link RestClient} Bean({@code v2TossPaymentsRestClient})을 빌드합니다.
     *
     * @param props 토스페이먼츠 연결 설정 프로퍼티
     * @param customizers 슬라이스 테스트 등에서 제공되는 선택적 {@link RestClientCustomizer} 공급자
     * @return 격리 구성된 토스페이먼츠 전용 {@link RestClient}
     */
    @Bean("v2TossPaymentsRestClient")
    public RestClient tossPaymentsRestClient(
            TossPaymentsProperties props,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(props.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(props.readTimeout());

        RestClient.Builder builder = RestClient.builder()
                .requestFactory(requestFactory);

        customizers.orderedStream().forEach(customizer -> customizer.customize(builder));

        return builder
                .baseUrl(props.baseUrl())
                .defaultHeaders(headers -> {
                    headers.setBasicAuth(props.secretKey(), "", StandardCharsets.UTF_8);
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    headers.setAccept(List.of(MediaType.APPLICATION_JSON));
                })
                .requestInterceptor(new TossPaymentsLoggingInterceptor())
                .build();
    }
}
