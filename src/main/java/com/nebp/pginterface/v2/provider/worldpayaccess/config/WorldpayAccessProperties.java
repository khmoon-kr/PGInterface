package com.nebp.pginterface.v2.provider.worldpayaccess.config;

import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 월드페이 엑세스(Worldpay Access) Payments API 연동의 기본 엔드포인트, API 버전 헤더 값 및
 * HTTP 타임아웃 설정을 {@code nebp.pg.v2.worldpayaccess} 프리픽스로 바인딩하는 설정 프로퍼티 레코드입니다.
 *
 * <p>멀티 스토어 환경에서는 가맹점·엔티티마다 HTTP Basic 인증 자격 증명이 달라지므로 인증 키를
 * 설정 파일에 고정하지 않고 요청마다 {@link com.nebp.pginterface.v2.core.http.BasicAuth}로 전달받습니다.
 *
 * @param baseUrl 월드페이 엑세스 기본 URL(운영 기본값: {@value #DEFAULT_BASE_URL}, 테스트: {@value #TRY_BASE_URL})
 * @param apiVersion {@code WP-Api-Version} 요청 헤더 값(기본값: {@value #DEFAULT_API_VERSION})
 * @param connectTimeout TCP 연결 타임아웃(양수, 기본값 5초)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수, 기본값 30초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.worldpayaccess")
public record WorldpayAccessProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue(DEFAULT_API_VERSION) String apiVersion,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout
) {

    /** 월드페이 엑세스 운영(Live) 기본 URL */
    public static final String DEFAULT_BASE_URL = "https://access.worldpay.com";
    /** 월드페이 엑세스 샌드박스(Try) 기본 URL */
    public static final String TRY_BASE_URL = "https://try.access.worldpay.com";
    /** 월드페이 엑세스 Payments API 기본 버전({@code 2024-06-01}) */
    public static final String DEFAULT_API_VERSION = "2024-06-01";
    /** 기본 HTTP 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    /** 기본 HTTP 읽기 타임아웃(30초) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(30);

    /**
     * 기본값을 보정하고 {@code baseUrl}의 스킴·호스트, {@code apiVersion}의 헤더 값 안전성 및
     * {@code connectTimeout}·{@code readTimeout}의 양수 여부를 검증합니다.
     */
    public WorldpayAccessProperties {
        baseUrl = validateBaseUrl(baseUrl);
        apiVersion = validateApiVersion(apiVersion);
        connectTimeout = validatePositiveDuration(connectTimeout, DEFAULT_CONNECT_TIMEOUT, "connectTimeout");
        readTimeout = validatePositiveDuration(readTimeout, DEFAULT_READ_TIMEOUT, "readTimeout");
    }

    /**
     * 기본 URL이 비어 있으면 운영 기본 URL을 적용하고 {@code http}/{@code https} 스킴과 호스트를 검증합니다.
     *
     * @param rawBaseUrl 입력된 기본 URL
     * @return 검증된 기본 URL 문자열
     */
    private static String validateBaseUrl(String rawBaseUrl) {
        String candidate = (rawBaseUrl == null || rawBaseUrl.isBlank()) ? DEFAULT_BASE_URL : rawBaseUrl;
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
