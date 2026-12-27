package com.nebp.pginterface.v2.core.support;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

/**
 * HTTP 헤더, URI 경로·쿼리, JSON·XML·Form-UrlEncoded 본문, 자유 텍스트 및 예외 원인 체인에서
 * 민감정보가 평문으로 노출되지 않도록 마스킹하는 불변 정책 기반 보안 유틸리티 클래스입니다.
 *
 * <p>코어 계층은 특정 PG 공급사의 URI 패턴을 내장하지 않으며, 공급사 모듈은
 * {@link #standard()}에서 {@link #withUriPattern(Pattern, String)},
 * {@link #withSensitiveHeaders(String...)}, {@link #withSensitiveFields(String...)}로
 * 전용 마스킹 정책을 확장해 로깅 인터셉터·오류 파서·전송 예외에 일관되게 주입합니다.
 */
public final class SensitiveDataMasker {

    private static final String MASK = "[MASKED]";
    private static final Set<String> DEFAULT_SENSITIVE_HEADERS = Set.of(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key"
    );
    private static final Set<String> DEFAULT_SENSITIVE_FIELDS = Set.of(
            "billingKey",
            "secretKey",
            "clientKey",
            "authKey",
            "accessToken",
            "refreshToken",
            "cardNumber",
            "cvc",
            "cvv",
            "securityCode",
            "cardPassword",
            "accountNumber",
            "account_number",
            "client_secret",
            "clientSecret",
            "payment_session_secret",
            "payment_session_token"
    );
    private static final SensitiveDataMasker STANDARD =
            new SensitiveDataMasker(List.of(), DEFAULT_SENSITIVE_HEADERS, DEFAULT_SENSITIVE_FIELDS);

    private final List<UriMaskRule> uriRules;
    private final Set<String> sensitiveHeaders;
    private final Set<String> sensitiveFields;
    private final Pattern jsonFieldPattern;
    private final Pattern xmlTagPattern;
    private final Pattern formFieldPattern;

    /**
     * URI 치환 규칙 목록과 민감 헤더·필드 집합으로 불변 마스커를 생성하고 JSON·XML·Form 정규식을 컴파일합니다.
     *
     * @param uriRules 적용할 URI·자유 텍스트 치환 규칙 목록
     * @param sensitiveHeaders 소문자로 정규화된 민감 HTTP 헤더명 집합
     * @param sensitiveFields 마스킹 대상 JSON 필드·XML 태그·Form/쿼리 파라미터명 집합
     */
    private SensitiveDataMasker(
            List<UriMaskRule> uriRules,
            Set<String> sensitiveHeaders,
            Set<String> sensitiveFields
    ) {
        this.uriRules = List.copyOf(uriRules);
        this.sensitiveHeaders = Set.copyOf(sensitiveHeaders);
        this.sensitiveFields = Set.copyOf(sensitiveFields);
        String fieldGroup = this.sensitiveFields.stream()
                .sorted(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()))
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        this.jsonFieldPattern = Pattern.compile(
                "\"(" + fieldGroup + ")\"\\s*:\\s*\"(?:[^\"\\\\]|\\\\.)*\"",
                Pattern.CASE_INSENSITIVE
        );
        this.xmlTagPattern = Pattern.compile(
                "<((?:[A-Za-z0-9_.-]+:)?(?:" + fieldGroup + "))((?:\\s[^>]*)?)>[^<]*</\\1>",
                Pattern.CASE_INSENSITIVE
        );
        this.formFieldPattern = Pattern.compile(
                "(^|[?&])([A-Za-z0-9_.-]+(?:(?:\\[|%5B)[A-Za-z0-9_.-]+(?:\\]|%5D))*(?:\\[|%5B)(?:"
                        + fieldGroup + "|number)(?:\\]|%5D)|(?:" + fieldGroup + "))=([^&\\s]*)",
                Pattern.CASE_INSENSITIVE
        );
    }

    /**
     * 기본 민감 헤더 및 JSON·XML·Form/쿼리 민감 필드 집합을 갖춘 표준 마스커 인스턴스를 반환합니다.
     *
     * @return 공급사 독립 표준 {@link SensitiveDataMasker}
     */
    public static SensitiveDataMasker standard() {
        return STANDARD;
    }

    /**
     * URI 및 자유 텍스트 마스킹 정규식 규칙을 추가한 새 불변 마스커를 반환합니다.
     *
     * @param pattern 치환 대상 정규식 패턴(필수)
     * @param replacement 정규식 치환 문자열(필수)
     * @return 규칙이 추가된 새 {@link SensitiveDataMasker}
     */
    public SensitiveDataMasker withUriPattern(Pattern pattern, String replacement) {
        Objects.requireNonNull(pattern, "pattern must not be null");
        Objects.requireNonNull(replacement, "replacement must not be null");
        List<UriMaskRule> nextRules = new ArrayList<>(this.uriRules);
        nextRules.add(new UriMaskRule(pattern, replacement));
        return new SensitiveDataMasker(nextRules, this.sensitiveHeaders, this.sensitiveFields);
    }

    /**
     * 추가로 마스킹할 HTTP 헤더 이름을 등록한 새 불변 마스커를 반환합니다.
     *
     * @param headerNames 추가 민감 헤더명 가변 인자(대소문자 무관, 공백·{@code null} 무시)
     * @return 헤더 규칙이 추가된 새 {@link SensitiveDataMasker}
     */
    public SensitiveDataMasker withSensitiveHeaders(String... headerNames) {
        Set<String> nextHeaders = new LinkedHashSet<>(this.sensitiveHeaders);
        if (headerNames != null) {
            for (String headerName : headerNames) {
                if (StringUtils.hasText(headerName)) {
                    nextHeaders.add(headerName.toLowerCase(Locale.ROOT));
                }
            }
        }
        return new SensitiveDataMasker(this.uriRules, nextHeaders, this.sensitiveFields);
    }

    /**
     * 추가로 마스킹할 JSON 필드, XML 태그 또는 Form/쿼리 파라미터 이름을 등록한 새 불변 마스커를 반환합니다.
     *
     * @param fieldOrTagNames 추가 민감 필드·태그명 가변 인자(공백·{@code null} 무시)
     * @return 필드 규칙이 추가된 새 {@link SensitiveDataMasker}
     */
    public SensitiveDataMasker withSensitiveFields(String... fieldOrTagNames) {
        Set<String> nextFields = new LinkedHashSet<>(this.sensitiveFields);
        if (fieldOrTagNames != null) {
            for (String field : fieldOrTagNames) {
                if (StringUtils.hasText(field)) {
                    nextFields.add(field);
                }
            }
        }
        return new SensitiveDataMasker(this.uriRules, this.sensitiveHeaders, nextFields);
    }

    /**
     * 등록된 URI 치환 규칙과 민감 쿼리 파라미터 패턴을 적용해 요청 URI를 마스킹합니다.
     *
     * @param uri 마스킹할 요청 {@link URI}
     * @return 민감 경로·쿼리가 가려진 URI 문자열({@code uri}가 {@code null}이면 빈 문자열)
     */
    public String maskUri(URI uri) {
        if (uri == null) {
            return "";
        }
        String result = uri.toString();
        for (UriMaskRule rule : uriRules) {
            result = rule.pattern().matcher(result).replaceAll(rule.replacement());
        }
        return formFieldPattern.matcher(result).replaceAll("$1$2=" + MASK);
    }

    /**
     * HTTP 헤더 맵에서 {@code Authorization} 헤더는 인증 스킴({@code Basic [MASKED]},
     * {@code Bearer [MASKED]} 등)만 남기고, 나머지 민감 헤더 값은 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @param headers 원본 {@link HttpHeaders}
     * @return 민감 헤더가 마스킹된 사본 헤더 맵
     */
    public Map<String, List<String>> maskHeaders(HttpHeaders headers) {
        Map<String, List<String>> masked = new LinkedHashMap<>();
        if (headers == null) {
            return masked;
        }
        headers.forEach((name, values) -> {
            String lowerName = name.toLowerCase(Locale.ROOT);
            if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                List<String> maskedValues = (values == null || values.isEmpty())
                        ? List.of(MASK)
                        : values.stream().map(SensitiveDataMasker::maskAuthorizationValue).toList();
                masked.put(name, maskedValues);
            } else if (sensitiveHeaders.contains(lowerName)) {
                masked.put(name, List.of(MASK));
            } else {
                masked.put(name, values != null ? List.copyOf(values) : List.of());
            }
        });
        return masked;
    }

    /**
     * JSON 문자열, XML 본문 및 Form-UrlEncoded 본문 내 등록된 민감 필드·태그·브래킷 파라미터 값을
     * {@code [MASKED]}로 치환한 뒤, 본문 내 자유 텍스트(예: 오류 {@code message})에 에코된
     * 공급사 토큰·URI 패턴까지 마스킹합니다.
     *
     * @param body 원본 JSON, XML 또는 Form-UrlEncoded 본문 문자열
     * @return 민감 필드와 토큰 패턴이 마스킹된 본문 문자열(공백이거나 {@code null}이면 빈 문자열)
     */
    public String maskBody(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        String jsonMasked = jsonFieldPattern.matcher(body).replaceAll("\"$1\":\"" + MASK + "\"");
        String xmlMasked = xmlTagPattern.matcher(jsonMasked).replaceAll("<$1$2>" + MASK + "</$1>");
        String result = formFieldPattern.matcher(xmlMasked).replaceAll("$1$2=" + MASK);
        for (UriMaskRule rule : uriRules) {
            result = rule.pattern().matcher(result).replaceAll(rule.replacement());
        }
        return result;
    }

    /**
     * 예외 메시지 등의 자유 텍스트에서 등록된 JSON·XML·Form/쿼리 민감 필드 패턴과 URI·토큰 치환 규칙을 모두 마스킹합니다.
     *
     * @param text 마스킹할 원본 텍스트
     * @return 민감정보가 치환된 텍스트(공백이거나 {@code null}이면 빈 문자열)
     */
    public String maskFreeText(String text) {
        return maskBody(text);
    }

    /**
     * 원인 예외 트리({@code cause} 및 {@code suppressed}) 전체를 재귀 검사해
     * 민감정보가 한 곳이라도 포함되어 있으면 {@code null}을 반환하고, 모두 안전할 때만 원본 예외를 반환합니다.
     *
     * @param cause 검사할 하위 원인 예외
     * @return 노출해도 안전한 원본 예외 또는 민감정보 포함 시 {@code null}
     */
    public Throwable sanitizeCause(Throwable cause) {
        if (cause == null) {
            return null;
        }
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        return isSafeCauseTree(cause, visited) ? cause : null;
    }

    /**
     * 순환 참조를 방지하면서 예외 노드의 메시지와 하위 {@code cause}·{@code suppressed} 예외를 재귀 검사합니다.
     *
     * @param node 검사할 예외 노드
     * @param visited 방문 완료 예외 집합
     * @return 예외 트리 전체에 민감정보가 없으면 {@code true}
     */
    private boolean isSafeCauseTree(Throwable node, Set<Throwable> visited) {
        if (node == null || !visited.add(node)) {
            return true;
        }
        String message = node.getMessage();
        if (message != null && !message.equals(maskFreeText(message))) {
            return false;
        }
        if (!isSafeCauseTree(node.getCause(), visited)) {
            return false;
        }
        for (Throwable suppressed : node.getSuppressed()) {
            if (!isSafeCauseTree(suppressed, visited)) {
                return false;
            }
        }
        return true;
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
     * URI 및 자유 텍스트에 순차 적용할 정규식 치환 규칙 레코드입니다.
     *
     * @param pattern 치환 대상 정규식 패턴
     * @param replacement 정규식 치환 문자열
     */
    private record UriMaskRule(Pattern pattern, String replacement) {
    }
}
