package com.nebp.pginterface.v2.core.support;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;

/**
 * 로그, 예외 메시지, 디버그 출력에서 인증 정보 및 빌링키 등 민감 데이터가 평문으로 노출되지 않도록
 * 마스킹 처리를 담당하는 보안 유틸리티 클래스입니다.
 */
public final class SensitiveDataMasker {

    private static final String MASK = "[MASKED]";
    private static final Pattern BILLING_URI_PATTERN =
            Pattern.compile("(/v1/billing/)(?!authorizations(?:/|$))([^/?#]+)");
    private static final Pattern SENSITIVE_JSON_FIELD_PATTERN = Pattern.compile(
            "\"(billingKey|secretKey|clientKey|authKey|accessToken)\"\\s*:\\s*\"(?:[^\"\\\\]|\\\\.)*\""
    );

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private SensitiveDataMasker() {
    }

    /**
     * 요청 URI 경로에 포함된 {@code /v1/billing/{billingKey}} 세그먼트를 {@code [MASKED]}로 치환합니다.
     * 단, 발급 엔드포인트 {@code /v1/billing/authorizations/...} 경로는 마스킹 대상에서 제외합니다.
     *
     * @param uri 마스킹할 요청 {@link URI}
     * @return 민감 경로가 가려진 URI 문자열({@code uri}가 {@code null}이면 빈 문자열)
     */
    public static String maskUri(URI uri) {
        if (uri == null) {
            return "";
        }
        return BILLING_URI_PATTERN.matcher(uri.toString()).replaceAll("$1" + MASK);
    }

    /**
     * HTTP 헤더 맵에서 {@code Authorization} 헤더 값을 스킴({@code Basic [MASKED]},
     * {@code Bearer [MASKED]} 등)만 남기고 가려 사본 맵을 반환합니다.
     *
     * @param headers 원본 {@link HttpHeaders}
     * @return 인증 헤더가 마스킹된 헤더 맵
     */
    public static Map<String, List<String>> maskHeaders(HttpHeaders headers) {
        Map<String, List<String>> masked = new LinkedHashMap<>();
        if (headers == null) {
            return masked;
        }
        headers.forEach((name, values) -> {
            if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                List<String> maskedValues = (values == null || values.isEmpty())
                        ? List.of(MASK)
                        : values.stream().map(SensitiveDataMasker::maskAuthorizationValue).toList();
                masked.put(name, maskedValues);
            } else {
                masked.put(name, values != null ? List.copyOf(values) : List.of());
            }
        });
        return masked;
    }

    /**
     * 단일 {@code Authorization} 헤더 값에서 인증 스킴({@code Basic}, {@code Bearer})만 보존하고
     * 자격 증명 토큰 본문은 {@code [MASKED]}로 치환합니다.
     *
     * @param value 원본 {@code Authorization} 헤더 값
     * @return 토큰이 마스킹된 인증 헤더 문자열
     */
    private static String maskAuthorizationValue(String value) {
        if (value == null) {
            return MASK;
        }
        if (value.regionMatches(true, 0, "Basic ", 0, 6)) {
            return "Basic " + MASK;
        }
        if (value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return "Bearer " + MASK;
        }
        return MASK;
    }

    /**
     * JSON 문자열 내 {@code billingKey}, {@code secretKey}, {@code clientKey}, {@code authKey},
     * {@code accessToken} 필드 값을 {@code [MASKED]}로 치환합니다.
     *
     * @param body 원본 JSON 본문 문자열
     * @return 민감 필드가 마스킹된 JSON 문자열(공백이거나 {@code null}이면 빈 문자열)
     */
    public static String maskJsonBody(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        return SENSITIVE_JSON_FIELD_PATTERN.matcher(body).replaceAll("\"$1\":\"" + MASK + "\"");
    }

    /**
     * 예외 메시지 등의 자유 텍스트에서 빌링 URI 경로와 민감 JSON 필드 패턴을 모두 마스킹합니다.
     *
     * @param text 마스킹할 원본 텍스트
     * @return 민감정보가 치환된 텍스트(공백이거나 {@code null}이면 빈 문자열)
     */
    public static String maskFreeText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String uriMasked = BILLING_URI_PATTERN.matcher(text).replaceAll("$1" + MASK);
        return SENSITIVE_JSON_FIELD_PATTERN.matcher(uriMasked).replaceAll("\"$1\":\"" + MASK + "\"");
    }
}
