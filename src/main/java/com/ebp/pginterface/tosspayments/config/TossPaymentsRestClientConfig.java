package com.ebp.pginterface.tosspayments.config;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(TossPaymentsProperties.class)
public class TossPaymentsRestClientConfig {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public RestClientCustomizer tossPaymentsRequestFactoryCustomizer(TossPaymentsProperties props) {
        return builder -> {
            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(props.connectTimeout())
                    .build();
            JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
            requestFactory.setReadTimeout(props.readTimeout());
            builder.requestFactory(requestFactory);
        };
    }

    @Bean
    public RestClient tossPaymentsRestClient(RestClient.Builder builder, TossPaymentsProperties props) {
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
