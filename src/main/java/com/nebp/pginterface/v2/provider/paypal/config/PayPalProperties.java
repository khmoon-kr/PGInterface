package com.nebp.pginterface.v2.provider.paypal.config;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;

/**
 * 페이팔(PayPal) Web SDK v6 및 REST API 연동을 위한 운영(Live)·샌드박스(Sandbox) 엔드포인트,
 * 기본 활성 환경, 응답 표현 수준({@code Prefer}) 및 HTTP 타임아웃을 {@code nebp.pg.v2.paypal} 프리픽스로
 * 바인딩하는 불변 설정 프로퍼티 레코드입니다.
 *
 * <p>스토어별 {@code Client ID}/{@code Client Secret} 또는 OAuth2 {@code access_token}은 설정 파일에
 * 고정하지 않고 요청마다 {@link PayPalAuth}({@link com.nebp.pginterface.v2.core.http.HttpAuth})로 전달합니다.
 *
 * @param baseUrl 페이팔 운영(Live) API 서버 기본 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param sandboxBaseUrl 페이팔 샌드박스(Sandbox) API 서버 기본 URL(기본값: {@value #SANDBOX_BASE_URL})
 * @param environment 기본 활성 엔드포인트 환경(기본값: {@link EndpointEnvironment#LIVE})
 * @param preferRepresentation {@code Prefer} 기본 헤더 값(기본값: {@value #DEFAULT_PREFER_REPRESENTATION})
 * @param connectTimeout TCP 연결 타임아웃(양수, 기본값 5초)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수, 기본값 30초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.paypal")
public record PayPalProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue(SANDBOX_BASE_URL) String sandboxBaseUrl,
        @DefaultValue("LIVE") EndpointEnvironment environment,
        @DefaultValue(DEFAULT_PREFER_REPRESENTATION) String preferRepresentation,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout
) {

    /** 페이팔 운영(Live) REST API 서버 기본 URL */
    public static final String DEFAULT_BASE_URL = "https://api-m.paypal.com";

    /** 페이팔 샌드박스(Sandbox) REST API 서버 기본 URL */
    public static final String SANDBOX_BASE_URL = "https://api-m.sandbox.paypal.com";

    /** Orders v2 · Payments v2 쓰기 API에서 전체 리소스 본문을 반환받기 위한 기본 {@code Prefer} 헤더 값 */
    public static final String DEFAULT_PREFER_REPRESENTATION = "return=representation";

    /** 기본 HTTP 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);

    /** 기본 HTTP 응답 읽기 타임아웃(30초) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(30);

    /**
     * 기본값을 보정하고 운영·샌드박스 URL의 스킴·호스트 및 연결·읽기 타임아웃의 양수 여부를 검증합니다.
     */
    public PayPalProperties {
        baseUrl = validateUrlOrDefault(baseUrl, DEFAULT_BASE_URL);
        sandboxBaseUrl = validateUrlOrDefault(sandboxBaseUrl, SANDBOX_BASE_URL);
        environment = (environment != null) ? environment : EndpointEnvironment.LIVE;
        preferRepresentation = validatePrefer(preferRepresentation);
        connectTimeout = validatePositiveDuration(connectTimeout, DEFAULT_CONNECT_TIMEOUT, "connectTimeout");
        readTimeout = validatePositiveDuration(readTimeout, DEFAULT_READ_TIMEOUT, "readTimeout");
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
     * 지정한 {@link EndpointEnvironment}에 대응하는 운영 또는 샌드박스 Base URL을 반환합니다.
     *
     * @param target 조회할 대상 엔드포인트 환경(필수)
     * @return {@code SANDBOX}이면 {@link #sandboxBaseUrl()}, {@code LIVE}이면 {@link #baseUrl()}
     */
    public String resolveBaseUrl(EndpointEnvironment target) {
        Objects.requireNonNull(target, "target must not be null");
        return target.isSandbox() ? sandboxBaseUrl : baseUrl;
    }

    /**
     * URL이 비어 있으면 기본값을 적용하고 {@code http}/{@code https} 스킴과 호스트를 검증합니다.
     *
     * @param rawUrl 입력된 URL 문자열
     * @param fallback 비어 있을 때 사용할 기본 URL
     * @return 검증된 Base URL 문자열
     */
    private static String validateUrlOrDefault(String rawUrl, String fallback) {
        String candidate = StringUtils.hasText(rawUrl) ? rawUrl.trim() : fallback;
        return RestClientOptions.validateBaseUrl(candidate);
    }

    /**
     * {@code Prefer} 헤더 설정값이 비어 있으면 기본값을 적용하고 제어문자가 없는지 검증합니다.
     *
     * @param rawPrefer 입력된 {@code Prefer} 값
     * @return 검증된 {@code Prefer} 헤더 값
     */
    private static String validatePrefer(String rawPrefer) {
        String candidate = StringUtils.hasText(rawPrefer) ? rawPrefer.trim() : DEFAULT_PREFER_REPRESENTATION;
        for (int i = 0; i < candidate.length(); i++) {
            if (Character.isISOControl(candidate.charAt(i))) {
                throw new IllegalArgumentException("preferRepresentation must not contain control characters");
            }
        }
        return candidate;
    }

    /**
     * 타임아웃 설정이 {@code null}이면 기본값을 적용하고 양수({@code > 0})인지 검증합니다.
     *
     * @param value 입력된 {@link Duration}
     * @param defaultValue {@code null}일 때 사용할 기본값
     * @param fieldName 예외 메시지에 표기할 필드명
     * @return 검증된 양수 {@link Duration}
     */
    private static Duration validatePositiveDuration(Duration value, Duration defaultValue, String fieldName) {
        Duration candidate = (value != null) ? value : defaultValue;
        if (candidate.isZero() || candidate.isNegative()) {
            throw new IllegalArgumentException(fieldName + " must be positive: " + candidate);
        }
        return candidate;
    }
}
