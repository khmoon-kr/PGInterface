package com.nebp.pginterface.v2.provider.checkoutcom.config;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;

/**
 * 체크아웃닷컴(Checkout.com) API 호출에 사용되는 운영(Live)·샌드박스(Sandbox) 기본 URL, 기본 활성 환경 및
 * 타임아웃 설정을 바인딩하는 불변 프로퍼티 레코드입니다.
 *
 * <p>멀티 스토어 환경에서 가맹점별 시크릿 키·OAuth 액세스 토큰, 운영/샌드박스 환경 구분 및 계정 고유 서브도메인
 * ({@code https://{prefix}.api.checkout.com}, {@code https://{prefix}.api.sandbox.checkout.com})은
 * 호출 시점에 {@link com.nebp.pginterface.v2.core.http.BearerAuth}와 클라이언트의
 * {@code forEnvironment} / {@code forSubdomain} / {@code withBaseUrl} 뷰로 동적 전환합니다.
 *
 * @param baseUrl 체크아웃닷컴 운영(Live) 기본 API 엔드포인트 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param sandboxBaseUrl 체크아웃닷컴 샌드박스(Sandbox) 기본 API 엔드포인트 URL(기본값: {@value #SANDBOX_BASE_URL})
 * @param environment 기본 활성 엔드포인트 환경(기본값: {@link EndpointEnvironment#LIVE})
 * @param connectTimeout TCP 연결 타임아웃(양수 필수, 기본값: 5초)
 * @param readTimeout 응답 읽기 타임아웃(양수 필수, 기본값: 30초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.checkoutcom")
public record CheckoutComProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue(SANDBOX_BASE_URL) String sandboxBaseUrl,
        @DefaultValue("LIVE") EndpointEnvironment environment,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout
) {

    /** 체크아웃닷컴 운영(Production) 기본 API URL */
    public static final String DEFAULT_BASE_URL = "https://api.checkout.com";

    /** 체크아웃닷컴 샌드박스(Sandbox) 기본 API URL */
    public static final String SANDBOX_BASE_URL = "https://api.sandbox.checkout.com";

    /** 기본 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);

    /** 기본 응답 읽기 타임아웃(30초) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(30);

    private static final Pattern SUBDOMAIN_PREFIX_PATTERN =
            Pattern.compile("^[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?$");

    /**
     * 운영·샌드박스 기본 URL의 스킴·호스트 유효성과 연결·읽기 타임아웃의 양수 여부를 검증합니다.
     */
    public CheckoutComProperties {
        baseUrl = validateUrlOrDefault(baseUrl, DEFAULT_BASE_URL);
        sandboxBaseUrl = validateUrlOrDefault(sandboxBaseUrl, SANDBOX_BASE_URL);
        environment = (environment != null) ? environment : EndpointEnvironment.LIVE;
        if (connectTimeout == null || connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("connectTimeout must be positive");
        }
        if (readTimeout == null || readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("readTimeout must be positive");
        }
    }

    /**
     * 운영(Live) 엔드포인트 URL({@link #baseUrl()})을 반환합니다.
     *
     * @return 검증된 운영 Base URL
     */
    public String liveBaseUrl() {
        return baseUrl;
    }

    /**
     * 설정된 기본 {@link #environment()}에 해당하는 활성 Base URL을 반환합니다.
     *
     * @return 기본 활성 환경의 Base URL
     */
    public String activeBaseUrl() {
        return resolveBaseUrl(environment);
    }

    /**
     * 지정한 {@link EndpointEnvironment}에 대응하는 운영 또는 샌드박스 기본 Base URL을 반환합니다.
     *
     * @param target 조회할 대상 엔드포인트 환경(필수)
     * @return {@code SANDBOX}이면 {@link #sandboxBaseUrl()}, {@code LIVE}이면 {@link #baseUrl()}
     */
    public String resolveBaseUrl(EndpointEnvironment target) {
        Objects.requireNonNull(target, "target must not be null");
        return target.isSandbox() ? sandboxBaseUrl : baseUrl;
    }

    /**
     * 가맹점 고유 서브도메인 접두사와 {@link EndpointEnvironment}에 대응하는 체크아웃닷컴 Base URL을 생성합니다.
     *
     * @param subdomainPrefix 계정 고유 서브도메인 레이블(영문·숫자·하이픈만 허용)
     * @param target 대상 엔드포인트 환경(필수)
     * @return {@code SANDBOX}이면 {@link #sandboxBaseUrl(String)}, {@code LIVE}이면 {@link #liveBaseUrl(String)}
     */
    public static String resolveSubdomainBaseUrl(String subdomainPrefix, EndpointEnvironment target) {
        Objects.requireNonNull(target, "target must not be null");
        return target.isSandbox() ? sandboxBaseUrl(subdomainPrefix) : liveBaseUrl(subdomainPrefix);
    }

    /**
     * 가맹점 계정에 할당된 고유 서브도메인 접두사({@code prefix})로 체크아웃닷컴 운영(Production)
     * Base URL({@code https://{prefix}.api.checkout.com})을 생성합니다.
     *
     * @param subdomainPrefix 계정 고유 서브도메인 레이블(영문·숫자·하이픈만 허용)
     * @return 검증된 운영 서브도메인 Base URL
     * @throws IllegalArgumentException {@code subdomainPrefix}가 비어 있거나 단일 DNS 레이블 형식이 아닌 경우
     */
    public static String liveBaseUrl(String subdomainPrefix) {
        return "https://" + validateSubdomainPrefix(subdomainPrefix) + ".api.checkout.com";
    }

    /**
     * 가맹점 계정에 할당된 고유 서브도메인 접두사({@code prefix})로 체크아웃닷컴 샌드박스(Sandbox)
     * Base URL({@code https://{prefix}.api.sandbox.checkout.com})을 생성합니다.
     *
     * @param subdomainPrefix 계정 고유 서브도메인 레이블(영문·숫자·하이픈만 허용)
     * @return 검증된 샌드박스 서브도메인 Base URL
     * @throws IllegalArgumentException {@code subdomainPrefix}가 비어 있거나 단일 DNS 레이블 형식이 아닌 경우
     */
    public static String sandboxBaseUrl(String subdomainPrefix) {
        return "https://" + validateSubdomainPrefix(subdomainPrefix) + ".api.sandbox.checkout.com";
    }

    /**
     * URL이 비어 있으면 지정된 기본 URL을 적용하고 스킴과 호스트 유효성을 검증합니다.
     *
     * @param rawUrl 입력된 URL
     * @param fallback 비어 있을 때 사용할 기본 URL
     * @return 검증된 Base URL 문자열
     */
    private static String validateUrlOrDefault(String rawUrl, String fallback) {
        String candidate = (rawUrl == null || rawUrl.isBlank()) ? fallback : rawUrl;
        return RestClientOptions.validateBaseUrl(candidate);
    }

    /**
     * 서브도메인 접두사가 단일 DNS 레이블 규칙을 만족하는지 검증하고 소문자로 정규화해 반환합니다.
     *
     * @param subdomainPrefix 검증할 서브도메인 접두사
     * @return 소문자로 정규화된 서브도메인 접두사
     */
    private static String validateSubdomainPrefix(String subdomainPrefix) {
        if (!StringUtils.hasText(subdomainPrefix) || !SUBDOMAIN_PREFIX_PATTERN.matcher(subdomainPrefix).matches()) {
            throw new IllegalArgumentException(
                    "subdomainPrefix must be a valid single DNS label (alphanumeric and hyphens)");
        }
        return subdomainPrefix.toLowerCase(Locale.ROOT);
    }
}
