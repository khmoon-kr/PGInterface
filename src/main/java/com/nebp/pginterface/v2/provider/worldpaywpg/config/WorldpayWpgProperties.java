package com.nebp.pginterface.v2.provider.worldpaywpg.config;

import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML Direct API 연동을 위한 운영(Live)·샌드박스(Secure-Test)
 * 엔드포인트, 기본 활성 환경 및 HTTP 타임아웃 설정을 {@code nebp.pg.v2.worldpaywpg} 프리픽스로 바인딩하는
 * 설정 프로퍼티 레코드입니다.
 *
 * <p>멀티 스토어 환경에서는 가맹점 코드({@code merchantCode})마다 XML Basic 인증 자격 증명과 대상 환경
 * (운영/샌드박스)이 달라질 수 있으므로 인증 키는 요청마다 {@link com.nebp.pginterface.v2.core.http.BasicAuth}로
 * 전달받고, 엔드포인트 환경은 프로퍼티 기본값 또는 클라이언트의 {@code forEnvironment(EndpointEnvironment)} 뷰로 전환합니다.
 *
 * @param baseUrl 월드페이 WPG 운영(Live) 기본 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param sandboxBaseUrl 월드페이 WPG 샌드박스(Secure-Test) 기본 URL(기본값: {@value #TEST_BASE_URL})
 * @param environment 기본 활성 엔드포인트 환경(기본값: {@link EndpointEnvironment#LIVE})
 * @param connectTimeout TCP 연결 타임아웃(양수, 기본값 5초)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수, 기본값 30초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.worldpaywpg")
public record WorldpayWpgProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue(TEST_BASE_URL) String sandboxBaseUrl,
        @DefaultValue("LIVE") EndpointEnvironment environment,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("30s") Duration readTimeout
) {

    /** 월드페이 WPG 운영(Live) 기본 URL */
    public static final String DEFAULT_BASE_URL = "https://secure.worldpay.com";
    /** 월드페이 WPG 테스트(Secure-Test) 기본 URL */
    public static final String TEST_BASE_URL = "https://secure-test.worldpay.com";
    /** 월드페이 WPG 샌드박스 기본 URL 상수 별칭 */
    public static final String SANDBOX_BASE_URL = TEST_BASE_URL;
    /** 월드페이 WPG XML Payment Service 고정 엔드포인트 경로 */
    public static final String PAYMENT_SERVICE_PATH = "/jsp/merchant/xml/paymentService.jsp";
    /** 기본 HTTP 연결 타임아웃(5초) */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    /** 기본 HTTP 읽기 타임아웃(30초) */
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(30);

    /**
     * 기본값을 보정하고 운영·샌드박스 URL의 {@code http}/{@code https} 스킴·호스트와
     * {@code connectTimeout}·{@code readTimeout}의 양수 여부를 검증합니다.
     */
    public WorldpayWpgProperties {
        baseUrl = validateUrlOrDefault(baseUrl, DEFAULT_BASE_URL);
        sandboxBaseUrl = validateUrlOrDefault(sandboxBaseUrl, TEST_BASE_URL);
        environment = (environment != null) ? environment : EndpointEnvironment.LIVE;
        connectTimeout = validatePositiveDuration(connectTimeout, DEFAULT_CONNECT_TIMEOUT, "connectTimeout");
        readTimeout = validatePositiveDuration(readTimeout, DEFAULT_READ_TIMEOUT, "readTimeout");
    }

    /**
     * 기본 설정값(운영 Live 활성, 5초/30초 타임아웃)으로 초기화된 프로퍼티 인스턴스를 생성합니다.
     *
     * @return 기본 {@link WorldpayWpgProperties} 인스턴스
     */
    public static WorldpayWpgProperties defaults() {
        return new WorldpayWpgProperties(
                DEFAULT_BASE_URL,
                TEST_BASE_URL,
                EndpointEnvironment.LIVE,
                DEFAULT_CONNECT_TIMEOUT,
                DEFAULT_READ_TIMEOUT
        );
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
