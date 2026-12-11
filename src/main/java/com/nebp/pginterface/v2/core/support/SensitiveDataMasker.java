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
    private static final Pattern SENSITIVE_JSON_FIELD_PATTERN =
            Pattern.compile("\"(billingKey|secretKey|clientKey|authKey)\"\\s*:\\s*\"(?:[^\"\\\\]|\\\\.)*\"");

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
     * HTTP 헤더 맵에서 {@code Authorization} 헤더 값을 {@code Basic [MASKED]}로 가려 사본 맵을 반환합니다.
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
                masked.put(name, List.of("Basic " + MASK));
            } else {
                masked.put(name, List.copyOf(values));
            }
        });
        return masked;
    }

    /**
     * JSON 문자열 내 {@code billingKey}, {@code secretKey}, {@code clientKey}, {@code authKey} 필드 값을
     * {@code [MASKED]}로 치환합니다.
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
