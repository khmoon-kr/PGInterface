package com.nebp.pginterface.v2.provider.tosspayments.config;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 토스페이먼츠 v2 API 연동의 공통 엔드포인트와 HTTP 타임아웃 설정을
 * {@code nebp.pg.v2.tosspayments} 프리픽스로 바인딩하는 설정 프로퍼티 레코드입니다.
 *
 * <p>멀티 스토어 환경에서는 가맹점마다 API 인증 키가 달라지므로 시크릿 키를 설정 파일에
 * 고정하지 않고 요청마다 {@link com.nebp.pginterface.v2.core.domain.PgCredentials}로 전달받습니다.
 *
 * @param baseUrl 토스페이먼츠 API 기본 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param connectTimeout TCP 연결 타임아웃(양수, 기본값 5초)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수, 기본값 20초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.tosspayments")
public record TossPaymentsProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("20s") Duration readTimeout
) {

    /** 기본 토스페이먼츠 API 운영 엔드포인트 URL */
    public static final String DEFAULT_BASE_URL = "https://api.tosspayments.com";
    /** 기본 HTTP 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    /** 기본 HTTP 읽기 타임아웃(20초) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(20);

    /**
     * 기본값을 보정하고 {@code baseUrl}의 {@code http}/{@code https} 스킴과
     * {@code connectTimeout}/{@code readTimeout}의 양수 여부를 검증합니다.
     */
    public TossPaymentsProperties {
        baseUrl = validateBaseUrl(baseUrl);
        connectTimeout = validatePositiveDuration(connectTimeout, DEFAULT_CONNECT_TIMEOUT, "connectTimeout");
        readTimeout = validatePositiveDuration(readTimeout, DEFAULT_READ_TIMEOUT, "readTimeout");
    }

    /**
     * 기본 URL이 비어 있으면 운영 기본 URL을 반환하고 {@code http}/{@code https} 스킴을 검증합니다.
     *
     * @param rawBaseUrl 입력된 기본 URL
     * @return 검증된 기본 URL 문자열
     */
    private static String validateBaseUrl(String rawBaseUrl) {
        String candidate = (rawBaseUrl == null || rawBaseUrl.isBlank()) ? DEFAULT_BASE_URL : rawBaseUrl;
        String scheme = URI.create(candidate).getScheme();
        String lower = scheme != null ? scheme.toLowerCase(Locale.ROOT) : "";
        if (!"http".equals(lower) && !"https".equals(lower)) {
            throw new IllegalArgumentException("toss payments baseUrl must use http or https scheme: " + candidate);
        }
        return candidate;
    }

    /**
     * 타임아웃 설정이 {@code null}이면 기본값을 반환하고, 양수({@code > 0})인지 검증합니다.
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
