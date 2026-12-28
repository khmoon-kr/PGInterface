package com.nebp.pginterface.v2.provider.naverpay.config;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 네이버페이(Naver Pay) 온라인 결제·자동결제 API 연동을 위한 운영(Live)·개발(Sandbox) 엔드포인트,
 * 기본 활성 환경, 파트너 경로 접두사 및 HTTP 타임아웃을 {@code nebp.pg.v2.naverpay} 프리픽스로 바인딩하는
 * 불변 설정 프로퍼티 레코드입니다.
 *
 * <p>네이버페이 공식 가이드에 따라 결제 승인·취소 API의 분산 트랜잭션 처리를 위해 기본 읽기 타임아웃은
 * 60초({@link #DEFAULT_READ_TIMEOUT})로 설정되며, 스토어별 {@code Client ID}/{@code Client Secret}/{@code Chain ID}는
 * 설정 파일에 고정하지 않고 요청마다 {@link NaverPayAuth}({@link com.nebp.pginterface.v2.core.http.HttpAuth})로 전달합니다.
 *
 * @param baseUrl 네이버페이 운영(Live) API 서버 기본 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param sandboxBaseUrl 네이버페이 개발(Sandbox) API 서버 기본 URL(기본값: {@value #SANDBOX_BASE_URL})
 * @param environment 기본 활성 엔드포인트 환경(기본값: {@link EndpointEnvironment#LIVE})
 * @param partnerPrefix API 경로 첫 세그먼트 파트너 접두사(기본값: {@value #DEFAULT_PARTNER_PREFIX})
 * @param connectTimeout TCP 연결 타임아웃(양수, 기본값 5초)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수, 기본값 60초 — 네이버페이 공식 권장값)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.naverpay")
public record NaverPayProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue(SANDBOX_BASE_URL) String sandboxBaseUrl,
        @DefaultValue("LIVE") EndpointEnvironment environment,
        @DefaultValue(DEFAULT_PARTNER_PREFIX) String partnerPrefix,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("60s") Duration readTimeout
) {

    /** 네이버페이 운영(Live) 백엔드 API 서버 기본 URL */
    public static final String DEFAULT_BASE_URL = "https://pay.paygate.naver.com";

    /** 네이버페이 개발(Sandbox) 백엔드 API 서버 기본 URL */
    public static final String SANDBOX_BASE_URL = "https://dev-pay.paygate.naver.com";

    /** 네이버페이 결제 API 기본 파트너 경로 세그먼트 */
    public static final String DEFAULT_PARTNER_PREFIX = "naverpay-partner";

    /** 기본 HTTP 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);

    /** 기본 HTTP 응답 읽기 타임아웃(60초 — 네이버페이 승인·취소 공식 권장값) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(60);

    /**
     * 기본값을 보정하고 운영·샌드박스 URL의 스킴·호스트, 파트너 경로 접두사의 경로 탐색 안전성 및
     * 연결·읽기 타임아웃의 양수 여부를 검증합니다.
     */
    public NaverPayProperties {
        baseUrl = validateUrlOrDefault(baseUrl, DEFAULT_BASE_URL);
        sandboxBaseUrl = validateUrlOrDefault(sandboxBaseUrl, SANDBOX_BASE_URL);
        environment = (environment != null) ? environment : EndpointEnvironment.LIVE;
        partnerPrefix = validatePartnerPrefix(partnerPrefix);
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
     * 지정한 {@link EndpointEnvironment}에 대응하는 운영 또는 개발(샌드박스) Base URL을 반환합니다.
     *
     * @param target 조회할 대상 엔드포인트 환경(필수)
     * @return {@code SANDBOX}이면 {@link #sandboxBaseUrl()}, {@code LIVE}이면 {@link #baseUrl()}
     */
    public String resolveBaseUrl(EndpointEnvironment target) {
        Objects.requireNonNull(target, "target must not be null");
        return target.isSandbox() ? sandboxBaseUrl : baseUrl;
    }

    /**
     * URL이 비어 있으면 지정된 기본 URL을 적용하고 {@code http}/{@code https} 스킴과 호스트를 검증합니다.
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
     * 파트너 경로 세그먼트가 비어 있으면 기본값({@value #DEFAULT_PARTNER_PREFIX})을 적용하고
     * 슬래시·점 세그먼트 등 경로 탐색 문자가 없는지 검증합니다.
     *
     * @param rawPrefix 입력된 파트너 경로 세그먼트
     * @return 검증된 단일 경로 세그먼트
     */
    private static String validatePartnerPrefix(String rawPrefix) {
        String candidate = (rawPrefix == null || rawPrefix.isBlank()) ? DEFAULT_PARTNER_PREFIX : rawPrefix.trim();
        return PathSegmentValidator.requireSafe(candidate, "partnerPrefix");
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
