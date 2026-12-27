package com.nebp.pginterface.v2.provider.omise.config;

import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;

/**
 * 오미세(Omise) REST API 호출에 사용되는 공통 기본 URL, API 버전 헤더 값 및 타임아웃을 바인딩하는
 * 불변 프로퍼티 레코드입니다.
 *
 * <p>가맹점별 시크릿 키({@code skey_...})는 설정 파일에 고정하지 않고 호출 시점에
 * {@link com.nebp.pginterface.v2.core.http.BasicAuth#of(String)}로 동적 전달합니다.
 *
 * @param baseUrl 오미세 기본 API 엔드포인트 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param apiVersion {@code Omise-Version} 헤더로 고정 전송할 공식 API 버전(기본값: {@value #DEFAULT_API_VERSION})
 * @param connectTimeout TCP 연결 타임아웃(양수 필수, 기본값: 5초)
 * @param readTimeout 응답 읽기 타임아웃(양수 필수, 기본값: 30초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.omise")
public record OmiseProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue(DEFAULT_API_VERSION) String apiVersion,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout
) {

    /** 오미세 공식 REST API 기본 URL */
    public static final String DEFAULT_BASE_URL = "https://api.omise.co";

    /** 오미세 최신 공식 API 버전 ({@code 2019-05-29}) */
    public static final String DEFAULT_API_VERSION = "2019-05-29";

    /** 기본 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);

    /** 기본 응답 읽기 타임아웃(30초) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(30);

    /**
     * 기본 URL의 스킴·호스트 유효성, API 버전 문자열 및 양수 타임아웃을 검증합니다.
     */
    public OmiseProperties {
        baseUrl = RestClientOptions.validateBaseUrl(baseUrl);
        if (!StringUtils.hasText(apiVersion)) {
            throw new IllegalArgumentException("apiVersion must not be blank");
        }
        for (int i = 0; i < apiVersion.length(); i++) {
            if (Character.isISOControl(apiVersion.charAt(i))) {
                throw new IllegalArgumentException("apiVersion contains invalid control characters");
            }
        }
        if (connectTimeout == null || connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("connectTimeout must be positive");
        }
        if (readTimeout == null || readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("readTimeout must be positive");
        }
    }
}
