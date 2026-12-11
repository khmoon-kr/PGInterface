package com.nebp.pginterface.v2.core.http;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.function.Function;
import org.springframework.util.StringUtils;

/**
 * {@link RestClientFactory}로 기반 JSON {@link org.springframework.web.client.RestClient}를
 * 생성할 때 필요한 클라이언트 이름, 기본 URL, 타임아웃 및 URI 로깅 마스킹 함수를 담는 불변 옵션 레코드입니다.
 *
 * @param clientName 로그 프리픽스에 사용할 클라이언트 식별 이름(필수)
 * @param baseUrl 호출 대상 기본 URL({@code http} 또는 {@code https} 스킴 필수)
 * @param connectTimeout HTTP TCP 연결 타임아웃(양수 필수)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수 필수)
 * @param uriMasker 로그 기록용 URI 마스킹 함수({@code Function<URI, String>}, 미지정 시 기본 {@link SensitiveDataMasker#maskUri(URI)})
 */
public record RestClientOptions(
        String clientName,
        String baseUrl,
        Duration connectTimeout,
        Duration readTimeout,
        Function<URI, String> uriMasker
) {

    /**
     * 클라이언트 이름, {@code http}/{@code https} 기본 URL 및 양수 타임아웃을 검증하고,
     * {@code uriMasker}가 지정되지 않으면 기본 마스킹 함수를 적용합니다.
     */
    public RestClientOptions {
        if (!StringUtils.hasText(clientName)) {
            throw new IllegalArgumentException("clientName must not be blank");
        }
        baseUrl = validateBaseUrl(baseUrl);
        validatePositiveDuration(connectTimeout, "connectTimeout");
        validatePositiveDuration(readTimeout, "readTimeout");
        uriMasker = (uriMasker != null) ? uriMasker : SensitiveDataMasker::maskUri;
    }

    /**
     * 기본 URI 마스킹({@link SensitiveDataMasker#maskUri(URI)})을 사용하는
     * {@link RestClientOptions}를 생성합니다.
     *
     * @param clientName 로그 식별용 클라이언트 이름
     * @param baseUrl 기본 URL
     * @param connectTimeout TCP 연결 타임아웃
     * @param readTimeout HTTP 읽기 타임아웃
     * @return 검증된 {@link RestClientOptions}
     */
    public static RestClientOptions of(
            String clientName,
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout
    ) {
        return new RestClientOptions(clientName, baseUrl, connectTimeout, readTimeout, SensitiveDataMasker::maskUri);
    }

    /**
     * 기본 URL이 비어 있지 않으며 {@code http} 또는 {@code https} 스킴을 사용하는지 검증합니다.
     *
     * @param rawBaseUrl 입력된 기본 URL 문자열
     * @return 검증된 기본 URL 문자열
     */
    private static String validateBaseUrl(String rawBaseUrl) {
        if (!StringUtils.hasText(rawBaseUrl)) {
            throw new IllegalArgumentException("baseUrl must not be blank");
        }
        String scheme = URI.create(rawBaseUrl).getScheme();
        String lower = scheme != null ? scheme.toLowerCase(Locale.ROOT) : "";
        if (!"http".equals(lower) && !"https".equals(lower)) {
            throw new IllegalArgumentException("baseUrl must use http or https scheme: " + rawBaseUrl);
        }
        return rawBaseUrl;
    }

    /**
     * 타임아웃 {@link Duration}이 {@code null}이 아니고 양수({@code > 0})인지 검증합니다.
     *
     * @param value 검증할 {@link Duration}
     * @param fieldName 예외 메시지에 표기할 필드명
     */
    private static void validatePositiveDuration(Duration value, String fieldName) {
        if (value == null || value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(fieldName + " must be positive: " + value);
        }
    }
}
