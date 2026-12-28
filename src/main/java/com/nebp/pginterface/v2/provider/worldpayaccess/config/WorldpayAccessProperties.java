package com.nebp.pginterface.v2.provider.worldpayaccess.config;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 월드페이 엑세스(Worldpay Access) Payments API 연동을 위한 운영(Live)·샌드박스(Try) 엔드포인트,
 * 기본 활성 환경, 버전 헤더 및 HTTP 타임아웃 설정을 {@code nebp.pg.v2.worldpayaccess} 프리픽스로
 * 바인딩하는 설정 프로퍼티 레코드입니다.
 *
 * <p>멀티 스토어 환경에서는 가맹점·엔티티마다 HTTP Basic 인증 자격 증명과 대상 환경(운영/샌드박스)이
 * 달라질 수 있으므로 인증 키는 요청마다 {@link com.nebp.pginterface.v2.core.http.BasicAuth}로 전달받고,
 * 엔드포인트 환경은 프로퍼티 기본값 또는 클라이언트의 {@code forEnvironment(EndpointEnvironment)} 뷰로 전환합니다.
 *
 * @param baseUrl 월드페이 엑세스 운영(Live) 기본 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param sandboxBaseUrl 월드페이 엑세스 샌드박스(Try) 기본 URL(기본값: {@value #TRY_BASE_URL})
 * @param environment 기본 활성 엔드포인트 환경(기본값: {@link EndpointEnvironment#LIVE})
 * @param apiVersion {@code WP-Api-Version} 요청 헤더 값(기본값: {@value #DEFAULT_API_VERSION})
 * @param connectTimeout TCP 연결 타임아웃(양수, 기본값 5초)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수, 기본값 30초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.worldpayaccess")
public record WorldpayAccessProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue(TRY_BASE_URL) String sandboxBaseUrl,
        @DefaultValue("LIVE") EndpointEnvironment environment,
        @DefaultValue(DEFAULT_API_VERSION) String apiVersion,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout
) {

    /** 월드페이 엑세스 운영(Live) 기본 URL */
    public static final String DEFAULT_BASE_URL = "https://access.worldpay.com";
    /** 월드페이 엑세스 샌드박스(Try) 기본 URL */
    public static final String TRY_BASE_URL = "https://try.access.worldpay.com";
    /** 월드페이 엑세스 샌드박스 기본 URL 상수 별칭 */
    public static final String SANDBOX_BASE_URL = TRY_BASE_URL;
    /** 월드페이 엑세스 Payments API 기본 버전({@code 2024-06-01}) */
    public static final String DEFAULT_API_VERSION = "2024-06-01";
    /** 기본 HTTP 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    /** 기본 HTTP 읽기 타임아웃(30초) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(30);

    /**
     * 기본값을 보정하고 운영·샌드박스 URL의 스킴·호스트, {@code apiVersion}의 헤더 값 안전성 및
     * {@code connectTimeout}·{@code readTimeout}의 양수 여부를 검증합니다.
     */
    public WorldpayAccessProperties {
        baseUrl = validateUrlOrDefault(baseUrl, DEFAULT_BASE_URL);
        sandboxBaseUrl = validateUrlOrDefault(sandboxBaseUrl, TRY_BASE_URL);
        environment = (environment != null) ? environment : EndpointEnvironment.LIVE;
        apiVersion = validateApiVersion(apiVersion);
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
     * 동일한 URL·타임아웃·버전 설정을 유지하면서 활성 {@link EndpointEnvironment}만 변경한 새 프로퍼티를 반환합니다.
     *
     * @param target 적용할 대상 엔드포인트 환경(필수)
     * @return 활성 환경이 변경된 {@link WorldpayAccessProperties}
     */
    public WorldpayAccessProperties withEnvironment(EndpointEnvironment target) {
        Objects.requireNonNull(target, "target must not be null");
        return new WorldpayAccessProperties(
                baseUrl,
                sandboxBaseUrl,
                target,
                apiVersion,
                connectTimeout,
                readTimeout
        );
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
     * API 버전 문자열이 비어 있으면 기본 버전({@value #DEFAULT_API_VERSION})을 적용하고
     * 공백·제어문자 포함 여부를 검증합니다.
     *
     * @param rawApiVersion 입력된 API 버전 문자열
     * @return 검증된 API 버전 문자열
     */
    private static String validateApiVersion(String rawApiVersion) {
        String candidate = (rawApiVersion == null || rawApiVersion.isBlank()) ? DEFAULT_API_VERSION : rawApiVersion;
        for (int i = 0; i < candidate.length(); i++) {
            char ch = candidate.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                throw new IllegalArgumentException("apiVersion contains invalid characters");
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
