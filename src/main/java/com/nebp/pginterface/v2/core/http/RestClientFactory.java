package com.nebp.pginterface.v2.core.http;

import java.net.http.HttpClient;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 다중 프로토콜(JSON·XML·Form-UrlEncoded) {@link RestClient}를 생성하고, 기반 클라이언트의
 * 커넥션 풀과 인터셉터를 재사용해 요청 단위로 동적 {@link HttpAuth} 및 Base URL 오버라이드를
 * 적용한 {@link RestClient} 뷰를 파생시키는 범용 HTTP 클라이언트 팩토리 클래스입니다.
 *
 * <p>외부 테스트용 {@link RestClientCustomizer}는 {@code requestFactory} 설정 직후,
 * 기본 URL·공통 헤더·로깅 인터셉터 지정 이전에 적용해 호스트 앱 및 공급사 설정이 덮어써지지
 * 않도록 보장합니다.
 */
public final class RestClientFactory {

    /**
     * 팩토리 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private RestClientFactory() {
    }

    /**
     * 주어진 {@link RestClientOptions}로 타임아웃·미디어 타입·기본 헤더·마스킹 로깅 인터셉터가
     * 설정된 기반 {@link RestClient}를 생성합니다.
     *
     * @param options 기본 URL, 타임아웃, 미디어 타입, 기본 헤더 및 마스킹 옵션
     * @return 구성된 기반 {@link RestClient}
     */
    public static RestClient createClient(RestClientOptions options) {
        return createClient(options, List.of());
    }

    /**
     * Spring {@link ObjectProvider}로 전달된 선택적 {@link RestClientCustomizer}를 반영해
     * 기반 {@link RestClient}를 생성합니다.
     *
     * @param options 기본 URL, 타임아웃, 미디어 타입, 기본 헤더 및 마스킹 옵션
     * @param customizers 슬라이스 테스트 등에서 제공되는 {@link RestClientCustomizer} 공급자(선택)
     * @return 구성된 기반 {@link RestClient}
     */
    public static RestClient createClient(
            RestClientOptions options,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        List<RestClientCustomizer> customizerList = (customizers != null)
                ? customizers.orderedStream().toList()
                : List.of();
        return createClient(options, customizerList);
    }

    /**
     * 지정된 {@link RestClientCustomizer} 목록을 {@code requestFactory} 직후에 적용한 뒤,
     * 기본 URL·미디어 타입·기본 헤더 및 마스킹 로깅 인터셉터를 설정해 {@link RestClient}를 빌드합니다.
     *
     * @param options 기본 URL, 타임아웃, 미디어 타입, 기본 헤더 및 마스킹 옵션
     * @param customizers 먼저 적용할 {@link RestClientCustomizer} 반복자(선택)
     * @return 구성된 기반 {@link RestClient}
     */
    public static RestClient createClient(
            RestClientOptions options,
            Iterable<RestClientCustomizer> customizers
    ) {
        Objects.requireNonNull(options, "options must not be null");

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(options.connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(options.readTimeout());

        RestClient.Builder builder = RestClient.builder()
                .requestFactory(requestFactory);

        if (customizers != null) {
            for (RestClientCustomizer customizer : customizers) {
                if (customizer != null) {
                    customizer.customize(builder);
                }
            }
        }

        return builder
                .baseUrl(options.baseUrl())
                .defaultHeaders(headers -> {
                    headers.setContentType(options.contentType());
                    headers.setAccept(options.acceptMediaTypes());
                    options.defaultHeaders().forEach(headers::set);
                })
                .requestInterceptor(new RestClientLoggingInterceptor(options.clientName(), options.masker()))
                .build();
    }

    /**
     * {@link #createClient(RestClientOptions)}로 위임해 JSON 기반 {@link RestClient}를 생성합니다.
     *
     * @param options 기본 URL, 타임아웃 및 로깅 옵션
     * @return 구성된 JSON 기반 {@link RestClient}
     */
    public static RestClient createJsonClient(RestClientOptions options) {
        return createClient(options);
    }

    /**
     * {@link #createClient(RestClientOptions, ObjectProvider)}로 위임해 JSON 기반 {@link RestClient}를 생성합니다.
     *
     * @param options 기본 URL, 타임아웃 및 로깅 옵션
     * @param customizers 슬라이스 테스트 등에서 제공되는 {@link RestClientCustomizer} 공급자(선택)
     * @return 구성된 JSON 기반 {@link RestClient}
     */
    public static RestClient createJsonClient(
            RestClientOptions options,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        return createClient(options, customizers);
    }

    /**
     * {@link #createClient(RestClientOptions, Iterable)}로 위임해 JSON 기반 {@link RestClient}를 생성합니다.
     *
     * @param options 기본 URL, 타임아웃 및 로깅 옵션
     * @param customizers 먼저 적용할 {@link RestClientCustomizer} 반복자(선택)
     * @return 구성된 JSON 기반 {@link RestClient}
     */
    public static RestClient createJsonClient(
            RestClientOptions options,
            Iterable<RestClientCustomizer> customizers
    ) {
        return createClient(options, customizers);
    }

    /**
     * 기반 {@link RestClient}의 하부 커넥션 풀·인터셉터를 공유하면서
     * 지정된 {@link HttpAuth} 인증 헤더가 적용된 {@link RestClient} 뷰를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 적용할 {@link HttpAuth} 전략
     * @return 동적 인증 헤더가 설정된 {@link RestClient}
     */
    public static RestClient withAuth(RestClient baseClient, HttpAuth auth) {
        return withAuth(baseClient, auth, null);
    }

    /**
     * 기반 {@link RestClient}의 하부 커넥션 풀·인터셉터를 공유하면서
     * 지정된 {@link HttpAuth} 인증 헤더와 선택적 Base URL 오버라이드가 적용된 {@link RestClient} 뷰를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 적용할 {@link HttpAuth} 전략
     * @param baseUrlOverride 요청 단위 Base URL 오버라이드(비어 있으면 기반 클라이언트 URL 유지)
     * @return 동적 인증 및 선택적 Base URL이 적용된 {@link RestClient}
     */
    public static RestClient withAuth(RestClient baseClient, HttpAuth auth, String baseUrlOverride) {
        Objects.requireNonNull(baseClient, "baseClient must not be null");
        Objects.requireNonNull(auth, "auth must not be null");
        RestClient.Builder builder = baseClient.mutate()
                .defaultHeaders(auth::apply);
        if (StringUtils.hasText(baseUrlOverride)) {
            builder.baseUrl(RestClientOptions.validateBaseUrl(baseUrlOverride));
        }
        return builder.build();
    }

    /**
     * 기반 {@link RestClient}에 {@link BasicAuth} 인증 헤더가 적용된 클라이언트를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 적용할 {@link BasicAuth}
     * @return Basic 인증 헤더가 설정된 {@link RestClient}
     */
    public static RestClient withBasicAuth(RestClient baseClient, BasicAuth auth) {
        return withAuth(baseClient, auth);
    }

    /**
     * 기반 {@link RestClient}에 {@link BearerAuth} 인증 헤더가 적용된 클라이언트를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 적용할 {@link BearerAuth}
     * @return Bearer 인증 헤더가 설정된 {@link RestClient}
     */
    public static RestClient withBearerAuth(RestClient baseClient, BearerAuth auth) {
        return withAuth(baseClient, auth);
    }
}
