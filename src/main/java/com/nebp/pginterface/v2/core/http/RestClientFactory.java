package com.nebp.pginterface.v2.core.http;

import java.net.http.HttpClient;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 JSON 기반 {@link RestClient}를 생성하고, 기반 클라이언트의 커넥션 풀과 인터셉터를
 * 재사용해 요청 단위로 동적 {@link HttpAuth}({@link BasicAuth}, {@link BearerAuth})를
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
     * 주어진 {@link RestClientOptions}로 타임아웃·JSON 헤더·마스킹 로깅 인터셉터가 설정된
     * 기반 {@link RestClient}를 생성합니다.
     *
     * @param options 기본 URL, 타임아웃 및 로깅 옵션
     * @return 구성된 JSON 기반 {@link RestClient}
     */
    public static RestClient createJsonClient(RestClientOptions options) {
        return createJsonClient(options, List.of());
    }

    /**
     * Spring {@link ObjectProvider}로 전달된 선택적 {@link RestClientCustomizer}를 반영해
     * JSON 기반 {@link RestClient}를 생성합니다.
     *
     * @param options 기본 URL, 타임아웃 및 로깅 옵션
     * @param customizers 슬라이스 테스트 등에서 제공되는 {@link RestClientCustomizer} 공급자(선택)
     * @return 구성된 JSON 기반 {@link RestClient}
     */
    public static RestClient createJsonClient(
            RestClientOptions options,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        List<RestClientCustomizer> customizerList = (customizers != null)
                ? customizers.orderedStream().toList()
                : List.of();
        return createJsonClient(options, customizerList);
    }

    /**
     * 지정된 {@link RestClientCustomizer} 목록을 {@code requestFactory} 직후에 적용한 뒤,
     * 기본 URL·JSON 공통 헤더 및 마스킹 로깅 인터셉터를 설정해 {@link RestClient}를 빌드합니다.
     *
     * @param options 기본 URL, 타임아웃 및 로깅 옵션
     * @param customizers 먼저 적용할 {@link RestClientCustomizer} 반복자(선택)
     * @return 구성된 JSON 기반 {@link RestClient}
     */
    public static RestClient createJsonClient(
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
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    headers.setAccept(List.of(MediaType.APPLICATION_JSON));
                })
                .requestInterceptor(new RestClientLoggingInterceptor(options.clientName(), options.uriMasker()))
                .build();
    }

    /**
     * 기반 {@link RestClient}의 하부 커넥션 풀·인터셉터를 공유하면서
     * 지정된 {@link HttpAuth} 인증 헤더가 기본 적용된 {@link RestClient} 뷰를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 적용할 {@link HttpAuth} 구현체
     * @return 동적 인증 헤더가 설정된 {@link RestClient}
     */
    public static RestClient withAuth(RestClient baseClient, HttpAuth auth) {
        Objects.requireNonNull(baseClient, "baseClient must not be null");
        Objects.requireNonNull(auth, "auth must not be null");
        return baseClient.mutate()
                .defaultHeaders(auth::apply)
                .build();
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
     * 기반 {@link RestClient}에 사용자명 단독(빈 비밀번호) HTTP Basic 인증 헤더가 적용된
     * 클라이언트를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param username Basic 인증 사용자명 또는 API 시크릿 키
     * @return Basic 인증 헤더가 설정된 {@link RestClient}
     */
    public static RestClient withBasicAuth(RestClient baseClient, String username) {
        return withAuth(baseClient, BasicAuth.of(username));
    }

    /**
     * 기반 {@link RestClient}에 사용자명과 비밀번호 기반 HTTP Basic 인증 헤더가 적용된
     * 클라이언트를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param username Basic 인증 사용자명
     * @param password Basic 인증 비밀번호
     * @return Basic 인증 헤더가 설정된 {@link RestClient}
     */
    public static RestClient withBasicAuth(RestClient baseClient, String username, String password) {
        return withAuth(baseClient, BasicAuth.of(username, password));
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

    /**
     * 기반 {@link RestClient}에 주어진 액세스 토큰으로 Bearer 인증 헤더가 적용된
     * 클라이언트를 생성합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param token Bearer 액세스 토큰
     * @return Bearer 인증 헤더가 설정된 {@link RestClient}
     */
    public static RestClient withBearerAuth(RestClient baseClient, String token) {
        return withAuth(baseClient, BearerAuth.of(token));
    }
}
