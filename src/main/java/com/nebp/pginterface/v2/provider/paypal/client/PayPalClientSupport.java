package com.nebp.pginterface.v2.provider.paypal.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.paypal.PayPalMasking;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalAuth;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalProperties;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalApiException;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalTransportException;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalErrorDetail;
import com.nebp.pginterface.v2.provider.paypal.response.PayPalErrorResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 페이팔 OAuth2, Orders v2, Payments v2 및 Vault v3 클라이언트가 공통으로 사용하는
 * 동적 인증·Base URL 검증, Form-UrlEncoded/JSON 요청 실행 및 구조화된 오류 변환 헬퍼 클래스입니다.
 */
final class PayPalClientSupport {

    /** 페이팔 공식 운영·샌드박스 API 서버 허용 HTTPS 도메인 집합 */
    static final Set<String> ALLOWED_HTTPS_DOMAINS = Set.of("paypal.com");

    private static final MediaType FORM_UTF8 =
            new MediaType("application", "x-www-form-urlencoded", StandardCharsets.UTF_8);

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private PayPalClientSupport() {
    }

    /**
     * 동적 Base URL 오버라이드가 프로퍼티에 설정된 Origin이거나 공식 페이팔 HTTPS 도메인에 속하며
     * 하위 경로 접두사를 포함하지 않는지 검증합니다.
     *
     * @param baseUrlOverride 검증할 Base URL 오버라이드
     * @param properties 페이팔 설정 프로퍼티
     * @return 후행 슬래시가 제거된 검증 완료 Base URL
     */
    static String validateBaseUrlOverride(String baseUrlOverride, PayPalProperties properties) {
        String normalized = RestClientOptions.validateBaseUrl(baseUrlOverride);
        URI allowed = resolveAllowedOrigin(normalized, properties);
        String rawPath = allowed.getRawPath();
        if (StringUtils.hasText(rawPath) && !"/".equals(rawPath)) {
            throw new IllegalArgumentException("baseUrlOverride must not contain a path prefix");
        }
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }

    /**
     * 대상 URL이 프로퍼티의 활성·운영·샌드박스 Origin 또는 공식 페이팔 HTTPS 도메인에 속하는지 확인합니다.
     *
     * @param candidateUrl 검증할 URL 문자열
     * @param properties 페이팔 프로퍼티
     * @return 검증을 통과한 {@link URI}
     */
    private static URI resolveAllowedOrigin(String candidateUrl, PayPalProperties properties) {
        try {
            return ActionUriValidator.requireAllowedUri(
                    candidateUrl, properties.activeBaseUrl(), ALLOWED_HTTPS_DOMAINS, "baseUrlOverride");
        } catch (IllegalArgumentException primaryEx) {
            for (String alt : List.of(properties.baseUrl(), properties.sandboxBaseUrl())) {
                try {
                    return ActionUriValidator.requireAllowedUri(
                            candidateUrl, alt, ALLOWED_HTTPS_DOMAINS, "baseUrlOverride");
                } catch (IllegalArgumentException ignored) {
                    // 다음 설정 Origin 시도
                }
            }
            throw primaryEx;
        }
    }


    /**
     * Form-UrlEncoded {@code POST} 요청을 실행하고 JSON 응답을 역직렬화합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param objectMapper JSON 매퍼
     * @param auth 요청 단위 인증 전략
     * @param baseUrlOverride 선택적 Base URL 오버라이드
     * @param operation 작업명
     * @param formBody 인코딩된 Form 본문
     * @param responseType 응답 DTO 클래스
     * @param uriTemplate URI 템플릿
     * @param <T> 응답 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T postForm(
            RestClient baseClient, ObjectMapper objectMapper, HttpAuth auth, String baseUrlOverride,
            String operation, String formBody, Class<T> responseType, String uriTemplate
    ) {
        RestClient client = RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
        return RestClientSupport.execute(
                () -> client.post()
                        .uri(uriTemplate)
                        .contentType(FORM_UTF8)
                        .body(formBody)
                        .retrieve()
                        .onStatus(HttpStatusCode::isError, (req, res) -> handleError(objectMapper, req, res))
                        .body(responseType),
                ex -> PayPalTransportException.from(operation, ex)
        );
    }

    /**
     * JSON {@code POST} 요청을 실행하고 응답 DTO를 반환합니다({@code requestBody}가 {@code null}이면 {@code "{}"}를 전송).
     *
     * @param baseClient 기반 {@link RestClient}
     * @param objectMapper JSON 매퍼
     * @param auth 요청 단위 인증 전략
     * @param baseUrlOverride 선택적 Base URL 오버라이드
     * @param operation 작업명
     * @param requestBody 요청 본문 객체({@code null}이면 빈 JSON 객체 전송)
     * @param idempotencyKey {@code PayPal-Request-Id} 멱등성 헤더 값(선택)
     * @param responseType 응답 DTO 클래스
     * @param uriTemplate URI 템플릿
     * @param uriVars 경로 변수 목록
     * @param <T> 응답 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T postJson(
            RestClient baseClient, ObjectMapper objectMapper, HttpAuth auth, String baseUrlOverride,
            String operation, Object requestBody, String idempotencyKey, Class<T> responseType,
            String uriTemplate, Object... uriVars
    ) {
        RestClient client = RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
        Object wireBody = (requestBody != null) ? requestBody : "{}";
        return RestClientSupport.execute(
                () -> client.post()
                        .uri(uriTemplate, uriVars)
                        .contentType(MediaType.APPLICATION_JSON)
                        .headers(h -> RestClientSupport.applyHeaderIfHasText(
                                h, PayPalAuth.PAYPAL_REQUEST_ID_HEADER, idempotencyKey))
                        .body(wireBody)
                        .retrieve()
                        .onStatus(HttpStatusCode::isError, (req, res) -> handleError(objectMapper, req, res))
                        .body(responseType),
                ex -> PayPalTransportException.from(operation, ex)
        );
    }

    /**
     * JSON {@code GET} 요청을 실행하고 응답 DTO를 반환합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param objectMapper JSON 매퍼
     * @param auth 요청 단위 인증 전략
     * @param baseUrlOverride 선택적 Base URL 오버라이드
     * @param operation 작업명
     * @param responseType 응답 DTO 클래스
     * @param uriTemplate URI 템플릿
     * @param uriVars 경로·쿼리 변수 목록
     * @param <T> 응답 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T getJson(
            RestClient baseClient, ObjectMapper objectMapper, HttpAuth auth, String baseUrlOverride,
            String operation, Class<T> responseType, String uriTemplate, Object... uriVars
    ) {
        RestClient client = RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
        return RestClientSupport.execute(
                () -> client.get()
                        .uri(uriTemplate, uriVars)
                        .retrieve()
                        .onStatus(HttpStatusCode::isError, (req, res) -> handleError(objectMapper, req, res))
                        .body(responseType),
                ex -> PayPalTransportException.from(operation, ex)
        );
    }

    /**
     * 본문이 없거나 {@code 204 No Content}를 반환하는 {@code PATCH} / {@code POST} / {@code DELETE} 요청을 실행합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param objectMapper JSON 매퍼
     * @param auth 요청 단위 인증 전략
     * @param baseUrlOverride 선택적 Base URL 오버라이드
     * @param operation 작업명
     * @param httpMethod {@code "PATCH"}, {@code "POST"}, {@code "DELETE"} 중 하나
     * @param requestBody 선택적 요청 본문({@code null} 허용)
     * @param idempotencyKey 선택적 {@code PayPal-Request-Id} 헤더 값
     * @param uriTemplate URI 템플릿
     * @param uriVars 경로 변수 목록
     */
    static void sendVoid(
            RestClient baseClient, ObjectMapper objectMapper, HttpAuth auth, String baseUrlOverride,
            String operation, String httpMethod, Object requestBody, String idempotencyKey,
            String uriTemplate, Object... uriVars
    ) {
        RestClient client = RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
        RestClientSupport.executeVoid(
                () -> {
                    RestClient.RequestBodySpec spec = switch (httpMethod) {
                        case "PATCH" -> client.patch().uri(uriTemplate, uriVars);
                        case "POST" -> client.post().uri(uriTemplate, uriVars);
                        default -> client.method(org.springframework.http.HttpMethod.DELETE).uri(uriTemplate, uriVars);
                    };
                    spec.headers(h -> RestClientSupport.applyHeaderIfHasText(
                            h, PayPalAuth.PAYPAL_REQUEST_ID_HEADER, idempotencyKey));
                    if (requestBody != null) {
                        spec.contentType(MediaType.APPLICATION_JSON).body(requestBody);
                    }
                    spec.retrieve()
                            .onStatus(HttpStatusCode::isError, (req, res) -> handleError(objectMapper, req, res))
                            .toBodilessEntity();
                },
                ex -> PayPalTransportException.from(operation, ex)
        );
    }

    /**
     * 페이팔 HTTP {@code 4xx}/{@code 5xx} 오류 본문을 파싱·마스킹해 {@link PayPalApiException}으로 변환합니다.
     *
     * @param objectMapper JSON 매퍼
     * @param request 원본 HTTP 요청
     * @param response 오류 HTTP 응답
     * @throws IOException 응답 스트림 읽기 실패 시
     */
    static void handleError(ObjectMapper objectMapper, HttpRequest request, ClientHttpResponse response)
            throws IOException {
        HttpStatusCode status = response.getStatusCode();
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);
        if (bodyBytes.length > 0) {
            try {
                PayPalErrorResponse parsed = objectMapper.readValue(bodyBytes, PayPalErrorResponse.class);
                throw toApiException(status, parsed);
            } catch (PayPalApiException apiEx) {
                throw apiEx;
            } catch (Exception ignored) {
                // 비정형 오류 본문 폴백
            }
        }
        String fallback = RestClientSupport.extractMaskedErrorText(response, bodyBytes, PayPalMasking.MASKER);
        throw new PayPalApiException(status, "HTTP_" + status.value(), firstText(fallback, "HTTP " + status.value()));
    }

    /**
     * 파싱된 {@link PayPalErrorResponse}에서 대표 이슈 코드와 마스킹된 메시지를 추출해 예외를 생성합니다.
     *
     * @param status HTTP 상태 코드
     * @param parsed 역직렬화된 페이팔 오류 응답
     * @return 구조화된 {@link PayPalApiException}
     */
    private static PayPalApiException toApiException(HttpStatusCode status, PayPalErrorResponse parsed) {
        List<PayPalErrorDetail> details = parsed.details();
        PayPalErrorDetail primary = details.isEmpty() ? null : details.get(0);
        String topName = firstText(parsed.name(), parsed.error());
        String code = firstText(primary != null ? primary.issue() : null, firstText(topName, "HTTP_" + status.value()));
        String baseMsg = firstText(parsed.message(), parsed.errorDescription());
        String detailDesc = (primary != null) ? primary.description() : null;
        String rawMsg = (StringUtils.hasText(baseMsg) && StringUtils.hasText(detailDesc))
                ? baseMsg + " (" + detailDesc + ")"
                : firstText(baseMsg, detailDesc);
        String maskedMsg = StringUtils.hasText(rawMsg)
                ? PayPalMasking.MASKER.maskFreeText(rawMsg)
                : "HTTP " + status.value();
        return new PayPalApiException(status, code, maskedMsg, topName, parsed.debugId(), details);
    }

    /**
     * 두 문자열 중 비어 있지 않은 첫 번째 문자열을 반환합니다.
     *
     * @param first 우선 후보 문자열
     * @param second 대체 후보 문자열
     * @return 비어 있지 않은 첫 문자열(둘 다 비어 있으면 {@code second})
     */
    private static String firstText(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }
}

