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

@Configuration("v2TossPaymentsRestClientConfig")
@EnableConfigurationProperties(TossPaymentsProperties.class)
public class TossPaymentsRestClientConfig {

    @Bean("v2TossPaymentsRestClient")
    public RestClient v2TossPaymentsRestClient(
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
