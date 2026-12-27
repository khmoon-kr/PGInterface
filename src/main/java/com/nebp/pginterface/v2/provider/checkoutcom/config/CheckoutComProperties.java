package com.nebp.pginterface.v2.provider.checkoutcom.config;

import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.time.Duration;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;

/**
 * 체크아웃닷컴(Checkout.com) API 호출에 사용되는 공통 기본 URL 및 타임아웃 설정을 바인딩하는
 * 불변 프로퍼티 레코드입니다.
 *
 * <p>멀티 스토어 환경에서 가맹점별 시크릿 키·OAuth 액세스 토큰 및 계정 고유 서브도메인
 * ({@code https://{prefix}.api.checkout.com})은 설정 파일에 고정하지 않고 호출 시점에
 * {@link com.nebp.pginterface.v2.core.http.BearerAuth}와 동적 Base URL 뷰로 전달합니다.
 *
 * @param baseUrl 체크아웃닷컴 기본 API 엔드포인트 URL(기본값: {@value #DEFAULT_BASE_URL})
 * @param connectTimeout TCP 연결 타임아웃(양수 필수, 기본값: 5초)
 * @param readTimeout 응답 읽기 타임아웃(양수 필수, 기본값: 30초)
 */
@ConfigurationProperties(prefix = "nebp.pg.v2.checkoutcom")
public record CheckoutComProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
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
     * 기본 URL의 스킴·호스트 유효성과 연결·읽기 타임아웃의 양수 여부를 검증합니다.
     */
    public CheckoutComProperties {
        baseUrl = RestClientOptions.validateBaseUrl(baseUrl);
        if (connectTimeout == null || connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("connectTimeout must be positive");
        }
        if (readTimeout == null || readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("readTimeout must be positive");
        }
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
