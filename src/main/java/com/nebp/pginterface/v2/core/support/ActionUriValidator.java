package com.nebp.pginterface.v2.core.support;

import com.nebp.pginterface.v2.core.http.RestClientOptions;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import org.springframework.util.StringUtils;

/**
 * HATEOAS 기반 API 응답에서 전달받은 후속 액션 링크({@code _links.*.href}, {@code _actions.*.href})를
 * HTTP 호출 전에 검증하고 퍼센트 이중 인코딩 없이 {@link URI}로 반환하는 공급사 독립 보안 유틸리티 클래스입니다.
 *
 * <p>동일 Origin({@code scheme + host + effectivePort}) 또는 명시적으로 허용된 HTTPS 다중 레이블 도메인만
 * 통과시켜 SSRF 및 {@code Authorization} 자격 증명 유출을 차단하며, 원문 경로의 사전 인코딩 문자를 보존합니다.
 */
public final class ActionUriValidator {

    private static final String HTTPS_SCHEME = "https";
    private static final int HTTPS_DEFAULT_PORT = 443;
    private static final int HTTP_DEFAULT_PORT = 80;

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private ActionUriValidator() {
    }

    /**
     * 액션 링크가 설정된 {@code configuredBaseUrl}과 동일한 Origin인지 검증하고,
     * 원문 인코딩을 유지한 {@link URI}를 반환합니다.
     *
     * @param actionHref 검증할 HATEOAS 액션 링크(절대 URL 또는 {@code /}로 시작하는 Origin 상대 경로)
     * @param configuredBaseUrl 프로바이더에 설정된 기본 Base URL
     * @param fieldName 예외 메시지에 표기할 필드명
     * @return 검증을 통과하고 재인코딩되지 않은 {@link URI}
     * @throws IllegalArgumentException URL 형식이 잘못되었거나 경로 탐색·허용되지 않은 Origin이 감지된 경우
     */
    public static URI requireSameOrigin(String actionHref, String configuredBaseUrl, String fieldName) {
        return requireAllowedUri(actionHref, configuredBaseUrl, Set.of(), fieldName);
    }

    /**
     * 액션 링크가 설정된 {@code configuredBaseUrl}과 동일한 Origin이거나
     * 허용된 HTTPS 다중 레이블 도메인({@code allowedHttpsDomains})에 속하는지 검증한 뒤,
     * 원문 인코딩을 유지한 {@link URI}를 반환합니다.
     *
     * @param actionHref 검증할 HATEOAS 액션 링크(절대 URL 또는 {@code /}로 시작하는 Origin 상대 경로)
     * @param configuredBaseUrl 프로바이더에 설정된 기본 Base URL
     * @param allowedHttpsDomains 추가로 허용할 HTTPS 다중 레이블 도메인 목록(예: {@code example.com})
     * @param fieldName 예외 메시지에 표기할 필드명
     * @return 검증을 통과하고 재인코딩되지 않은 {@link URI}
     * @throws IllegalArgumentException URL 형식·도메인 정책이 잘못되었거나 허용되지 않은 Origin이 감지된 경우
     */
    public static URI requireAllowedUri(
            String actionHref,
            String configuredBaseUrl,
            Set<String> allowedHttpsDomains,
            String fieldName
    ) {
        URI baseUri = URI.create(RestClientOptions.validateBaseUrl(configuredBaseUrl));
        URI targetUri = parseAndValidateStructure(actionHref, fieldName);
        if (!targetUri.isAbsolute()) {
            return resolveRelativePath(targetUri, baseUri, fieldName);
        }
        if (isSameOrigin(targetUri, baseUri) || isAllowedHttpsDomain(targetUri, baseUri, allowedHttpsDomains)) {
            return targetUri;
        }
        throw new IllegalArgumentException(fieldName + " origin does not match configured baseUrl or allowed domains");
    }

    /**
     * 액션 링크 문자열의 공백·제어문자·백슬래시, {@code userInfo}, {@code fragment} 및
     * RFC 3986 점 세그먼트({@code .}, {@code ..}) 경로 탐색 여부를 검증해 {@link URI}로 파싱합니다.
     *
     * @param actionHref 검증할 액션 링크 문자열
     * @param fieldName 예외 메시지에 표기할 필드명
     * @return 구조 검증을 통과한 {@link URI}
     * @throws IllegalArgumentException 비어 있거나 안전하지 않은 URI 구조인 경우
     */
    private static URI parseAndValidateStructure(String actionHref, String fieldName) {
        if (!StringUtils.hasText(actionHref) || containsUnsafeChars(actionHref)) {
            throw new IllegalArgumentException(fieldName + " contains invalid characters or is blank");
        }
        URI targetUri;
        try {
            targetUri = URI.create(actionHref);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(fieldName + " is not a valid URI", ex);
        }
        if (targetUri.getRawUserInfo() != null
                || targetUri.getRawFragment() != null
                || hasDotSegment(targetUri.getRawPath())) {
            throw new IllegalArgumentException(fieldName + " contains disallowed URI components or path traversal");
        }
        return targetUri;
    }

    /**
     * 문자열 내에 공백, ISO 제어 문자 또는 백슬래시({@code \})가 포함되어 있는지 검사합니다.
     *
     * @param value 검사할 문자열
     * @return 허용되지 않은 문자가 포함되어 있으면 {@code true}
     */
    private static boolean containsUnsafeChars(String value) {
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch) || ch == '\\') {
                return true;
            }
        }
        return false;
    }

    /**
     * 원문 경로를 슬래시({@code /}) 기준으로 분리해 각 세그먼트가 {@code .}, {@code ..}
     * 또는 퍼센트 인코딩된 점 세그먼트({@code %2e}, {@code %2E})인지 검사합니다.
     *
     * <p>암호화 토큰 내부의 {@code ..} 부분 문자열을 오탐하지 않도록 세그먼트 단위로만 판별합니다.
     *
     * @param rawPath URI의 원문 경로 문자열
     * @return 경로 탐색 점 세그먼트가 존재하면 {@code true}
     */
    private static boolean hasDotSegment(String rawPath) {
        if (rawPath == null || rawPath.isEmpty()) {
            return false;
        }
        for (String segment : rawPath.split("/", -1)) {
            String normalized = segment.toLowerCase(Locale.ROOT).replace("%2e", ".");
            if (".".equals(normalized) || "..".equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    /**
     * {@code /}로 시작하는 Origin 상대 경로를 {@code baseUri}의 스킴·권한부에 재인코딩 없이 결합합니다.
     *
     * @param targetUri 상대 {@link URI}
     * @param baseUri 설정된 기준 Base {@link URI}
     * @param fieldName 예외 메시지에 표기할 필드명
     * @return 원문 인코딩을 유지한 절대 {@link URI}
     * @throws IllegalArgumentException 스킴 상대 URL({@code //host})이거나 {@code /}로 시작하지 않는 경우
     */
    private static URI resolveRelativePath(URI targetUri, URI baseUri, String fieldName) {
        String rawPath = targetUri.getRawPath();
        if (targetUri.getRawAuthority() != null || rawPath == null || !rawPath.startsWith("/")) {
            throw new IllegalArgumentException(fieldName + " must be an absolute URL or an origin-relative path");
        }
        StringBuilder resolved = new StringBuilder();
        resolved.append(baseUri.getScheme()).append("://").append(baseUri.getRawAuthority()).append(rawPath);
        String rawQuery = targetUri.getRawQuery();
        if (rawQuery != null) {
            resolved.append('?').append(rawQuery);
        }
        return URI.create(resolved.toString());
    }

    /**
     * 대상 URI와 기준 URI의 스킴·호스트·유효 포트가 동일한 Origin인지 비교합니다.
     *
     * @param targetUri 검증 대상 {@link URI}
     * @param baseUri 기준 Base {@link URI}
     * @return 동일한 Origin이면 {@code true}
     */
    private static boolean isSameOrigin(URI targetUri, URI baseUri) {
        String targetScheme = targetUri.getScheme();
        String targetHost = targetUri.getHost();
        String baseHost = baseUri.getHost();
        if (targetScheme == null || targetHost == null || baseHost == null) {
            return false;
        }
        return targetScheme.equalsIgnoreCase(baseUri.getScheme())
                && targetHost.equalsIgnoreCase(baseHost)
                && effectivePort(targetUri) == effectivePort(baseUri);
    }

    /**
     * 기준 및 대상이 모두 HTTPS(표준 포트 443)인지 확인한 뒤 대상 호스트가 허용 도메인 목록과 일치하는지 검사합니다.
     *
     * @param targetUri 검증 대상 {@link URI}
     * @param baseUri 기준 Base {@link URI}
     * @param allowedHttpsDomains 허용된 HTTPS 다중 레이블 도메인 집합
     * @return 허용된 HTTPS 도메인 및 포트와 일치하면 {@code true}
     */
    private static boolean isAllowedHttpsDomain(URI targetUri, URI baseUri, Set<String> allowedHttpsDomains) {
        if (allowedHttpsDomains == null || allowedHttpsDomains.isEmpty()) {
            return false;
        }
        if (!HTTPS_SCHEME.equalsIgnoreCase(baseUri.getScheme())
                || !HTTPS_SCHEME.equalsIgnoreCase(targetUri.getScheme())) {
            return false;
        }
        String targetHost = targetUri.getHost();
        if (targetHost == null || effectivePort(targetUri) != HTTPS_DEFAULT_PORT) {
            return false;
        }
        String lowerHost = targetHost.toLowerCase(Locale.ROOT);
        for (String domain : allowedHttpsDomains) {
            if (matchesHttpsDomain(lowerHost, domain)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 허용 도메인 항목이 공백·단일 레이블({@code com} 등)·잘못된 형식이 아닌지 검증한 뒤
     * 대상 호스트와 정확히 일치하거나 하위 서브도메인인지 비교합니다.
     *
     * @param lowerHost 소문자로 정규화된 대상 호스트명
     * @param rawDomain 허용 도메인 설정값
     * @return 정확히 일치하거나 하위 서브도메인이면 {@code true}
     * @throws IllegalArgumentException 허용 도메인 항목이 비어 있거나 다중 레이블 도메인이 아닌 경우
     */
    private static boolean matchesHttpsDomain(String lowerHost, String rawDomain) {
        if (!StringUtils.hasText(rawDomain) || containsUnsafeChars(rawDomain)) {
            throw new IllegalArgumentException("allowedHttpsDomains must not contain blank or invalid entries");
        }
        String normalized = rawDomain.toLowerCase(Locale.ROOT);
        if (normalized.startsWith(".")) {
            normalized = normalized.substring(1);
        }
        if (normalized.indexOf('.') <= 0 || normalized.endsWith(".") || normalized.contains("..")) {
            throw new IllegalArgumentException("allowedHttpsDomains entry must be a multi-label domain: " + rawDomain);
        }
        return lowerHost.equals(normalized) || lowerHost.endsWith("." + normalized);
    }

    /**
     * URI에 명시된 포트를 반환하며, 생략된 경우 스킴별 표준 포트(HTTPS 443, HTTP 80)를 반환합니다.
     *
     * @param uri 포트를 확인할 {@link URI}
     * @return 유효 포트 번호
     */
    private static int effectivePort(URI uri) {
        int port = uri.getPort();
        if (port != -1) {
            return port;
        }
        return HTTPS_SCHEME.equalsIgnoreCase(uri.getScheme()) ? HTTPS_DEFAULT_PORT : HTTP_DEFAULT_PORT;
    }
}
