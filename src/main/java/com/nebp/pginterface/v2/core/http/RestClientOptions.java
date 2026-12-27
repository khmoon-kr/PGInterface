package com.nebp.pginterface.v2.core.http;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;

/**
 * {@link RestClientFactory}로 기반 다중 프로토콜(JSON·XML·Form-UrlEncoded)
 * {@link org.springframework.web.client.RestClient}를
 * 생성할 때 필요한 클라이언트 이름, 기본 URL, 타임아웃, 미디어 타입, 기본 헤더 및
 * 민감정보 마스킹 정책을 담는 불변 옵션 레코드입니다.
 *
 * @param clientName 로그 프리픽스에 사용할 클라이언트 식별 이름(필수)
 * @param baseUrl 호출 대상 기본 URL({@code http}/{@code https} 스킴 및 호스트 필수)
 * @param connectTimeout HTTP TCP 연결 타임아웃(양수 필수)
 * @param readTimeout HTTP 응답 읽기 타임아웃(양수 필수)
 * @param contentType 기본 요청 {@code Content-Type}(미지정 시 {@code application/json})
 * @param acceptMediaTypes 기본 요청 {@code Accept} 미디어 타입 목록(미지정 시 {@code [application/json]})
 * @param defaultHeaders 모든 요청에 공통 적용할 추가 기본 헤더 맵(예: API 버전 헤더)
 * @param masker 로깅·오류·전송 예외에 적용할 {@link SensitiveDataMasker} 정책(미지정 시 {@link SensitiveDataMasker#standard()})
 */
public record RestClientOptions(
        String clientName,
        String baseUrl,
        Duration connectTimeout,
        Duration readTimeout,
        MediaType contentType,
        List<MediaType> acceptMediaTypes,
        Map<String, String> defaultHeaders,
        SensitiveDataMasker masker
) {

    private static final MediaType TEXT_XML_UTF8 = new MediaType("text", "xml", StandardCharsets.UTF_8);
    private static final MediaType FORM_URLENCODED_UTF8 =
            new MediaType("application", "x-www-form-urlencoded", StandardCharsets.UTF_8);

    /**
     * 클라이언트 이름, 기본 URL(스킴·호스트), 양수 타임아웃 및 헤더 안전성을 검증하고
     * 미지정 선택 항목에 표준 기본값과 불변 사본을 적용합니다.
     */
    public RestClientOptions {
        if (!StringUtils.hasText(clientName)) {
            throw new IllegalArgumentException("clientName must not be blank");
        }
        baseUrl = validateBaseUrl(baseUrl);
        validatePositiveDuration(connectTimeout, "connectTimeout");
        validatePositiveDuration(readTimeout, "readTimeout");
        contentType = (contentType != null) ? contentType : MediaType.APPLICATION_JSON;
        acceptMediaTypes = (acceptMediaTypes == null || acceptMediaTypes.isEmpty())
                ? List.of(MediaType.APPLICATION_JSON)
                : List.copyOf(acceptMediaTypes);
        defaultHeaders = copyAndValidateHeaders(defaultHeaders);
        masker = (masker != null) ? masker : SensitiveDataMasker.standard();
    }

    /**
     * 표준 JSON 미디어 타입과 기본 마스킹 정책({@link SensitiveDataMasker#standard()})을 사용하는
     * {@link RestClientOptions}를 생성합니다.
     *
     * @param clientName 로그 식별용 클라이언트 이름
     * @param baseUrl 기본 URL
     * @param connectTimeout TCP 연결 타임아웃
     * @param readTimeout HTTP 읽기 타임아웃
     * @return 검증된 JSON {@link RestClientOptions}
     */
    public static RestClientOptions of(
            String clientName,
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout
    ) {
        return of(clientName, baseUrl, connectTimeout, readTimeout, SensitiveDataMasker.standard());
    }

    /**
     * 표준 JSON 미디어 타입과 지정된 {@link SensitiveDataMasker} 정책을 사용하는
     * {@link RestClientOptions}를 생성합니다.
     *
     * @param clientName 로그 식별용 클라이언트 이름
     * @param baseUrl 기본 URL
     * @param connectTimeout TCP 연결 타임아웃
     * @param readTimeout HTTP 읽기 타임아웃
     * @param masker 적용할 {@link SensitiveDataMasker} 정책
     * @return 검증된 JSON {@link RestClientOptions}
     */
    public static RestClientOptions of(
            String clientName,
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout,
            SensitiveDataMasker masker
    ) {
        return new RestClientOptions(
                clientName,
                baseUrl,
                connectTimeout,
                readTimeout,
                MediaType.APPLICATION_JSON,
                List.of(MediaType.APPLICATION_JSON),
                Map.of(),
                masker
        );
    }

    /**
     * XML 요청·응답({@code text/xml; charset=UTF-8}, {@code Accept: text/xml, application/xml})과
     * 지정된 {@link SensitiveDataMasker} 정책을 사용하는 {@link RestClientOptions}를 생성합니다.
     *
     * @param clientName 로그 식별용 클라이언트 이름
     * @param baseUrl 기본 URL
     * @param connectTimeout TCP 연결 타임아웃
     * @param readTimeout HTTP 읽기 타임아웃
     * @param masker 적용할 {@link SensitiveDataMasker} 정책
     * @return 검증된 XML {@link RestClientOptions}
     */
    public static RestClientOptions xml(
            String clientName,
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout,
            SensitiveDataMasker masker
    ) {
        return new RestClientOptions(
                clientName,
                baseUrl,
                connectTimeout,
                readTimeout,
                TEXT_XML_UTF8,
                List.of(MediaType.TEXT_XML, MediaType.APPLICATION_XML),
                Map.of(),
                masker
        );
    }

    /**
     * Form-UrlEncoded 요청 및 JSON 응답({@code application/x-www-form-urlencoded; charset=UTF-8},
     * {@code Accept: application/json})과 지정된 {@link SensitiveDataMasker} 정책을 사용하는
     * {@link RestClientOptions}를 생성합니다.
     *
     * @param clientName 로그 식별용 클라이언트 이름
     * @param baseUrl 기본 URL
     * @param connectTimeout TCP 연결 타임아웃
     * @param readTimeout HTTP 읽기 타임아웃
     * @param masker 적용할 {@link SensitiveDataMasker} 정책
     * @return 검증된 Form-UrlEncoded/JSON {@link RestClientOptions}
     */
    public static RestClientOptions formUrlEncoded(
            String clientName,
            String baseUrl,
            Duration connectTimeout,
            Duration readTimeout,
            SensitiveDataMasker masker
    ) {
        return new RestClientOptions(
                clientName,
                baseUrl,
                connectTimeout,
                readTimeout,
                FORM_URLENCODED_UTF8,
                List.of(MediaType.APPLICATION_JSON),
                Map.of(),
                masker
        );
    }

    /**
     * 기존 옵션에 공통 기본 헤더(예: {@code WP-Api-Version}, {@code Omise-Version})를 설정한
     * 새 불변 {@link RestClientOptions}를 반환합니다.
     *
     * @param headers 설정할 기본 HTTP 헤더 맵
     * @return 기본 헤더가 반영된 새 {@link RestClientOptions}
     */
    public RestClientOptions withDefaultHeaders(Map<String, String> headers) {
        return new RestClientOptions(
                clientName,
                baseUrl,
                connectTimeout,
                readTimeout,
                contentType,
                acceptMediaTypes,
                headers,
                masker
        );
    }

    /**
     * 기본 URL이 비어 있지 않으며 {@code http} 또는 {@code https} 스킴과 호스트를 모두 포함하는지 검증합니다.
     *
     * @param rawBaseUrl 입력된 기본 URL 문자열
     * @return 검증된 기본 URL 문자열
     * @throws IllegalArgumentException URL이 비어 있거나 허용되지 않은 스킴이거나 호스트가 없는 경우
     */
    public static String validateBaseUrl(String rawBaseUrl) {
        if (!StringUtils.hasText(rawBaseUrl)) {
            throw new IllegalArgumentException("baseUrl must not be blank");
        }
        URI uri = URI.create(rawBaseUrl);
        String scheme = uri.getScheme();
        String lower = (scheme != null) ? scheme.toLowerCase(Locale.ROOT) : "";
        if ((!"http".equals(lower) && !"https".equals(lower)) || !StringUtils.hasText(uri.getHost())) {
            throw new IllegalArgumentException("baseUrl must use http/https scheme with a valid host: " + rawBaseUrl);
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

    /**
     * 기본 헤더 맵의 키·값 안전성을 검증하고 불변 사본을 반환합니다.
     *
     * @param headers 입력 헤더 맵
     * @return 검증된 불변 헤더 맵
     */
    private static Map<String, String> copyAndValidateHeaders(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            return Map.of();
        }
        Map<String, String> copy = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            validateHeaderText(entry.getKey(), "defaultHeader name", true);
            validateHeaderText(entry.getValue(), "defaultHeader value", false);
            copy.put(entry.getKey(), entry.getValue());
        }
        return Map.copyOf(copy);
    }

    /**
     * 헤더 이름 또는 값이 비어 있지 않고 ISO 제어문자(이름의 경우 공백·콜론 포함)를 갖지 않는지 검증합니다.
     *
     * @param text 검증할 헤더 텍스트
     * @param label 예외 메시지에 표기할 항목명
     * @param forbidWhitespaceAndColon 공백 및 콜론({@code :}) 금지 여부
     */
    private static void validateHeaderText(String text, String label, boolean forbidWhitespaceAndColon) {
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isISOControl(ch)
                    || (forbidWhitespaceAndColon && (Character.isWhitespace(ch) || ch == ':'))) {
                throw new IllegalArgumentException(label + " contains invalid characters");
            }
        }
    }
}
