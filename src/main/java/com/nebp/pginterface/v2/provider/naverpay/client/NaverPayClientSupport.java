package com.nebp.pginterface.v2.provider.naverpay.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.naverpay.NaverPayMasking;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayAuth;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayProperties;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayApiException;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayTransportException;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayErrorResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 네이버페이 단건결제·자동결제 클라이언트가 공통으로 사용하는 동적 인증·Base URL 검증,
 * Form-UrlEncoded / JSON 요청 전송, HTTP 오류 및 HTTP 200 비즈니스 실패 코드 변환 헬퍼 클래스입니다.
 */
final class NaverPayClientSupport {

    /** 네이버페이 공식 운영·개발 백엔드 API 서버 허용 HTTPS 도메인 집합 */
    static final Set<String> ALLOWED_HTTPS_DOMAINS = Set.of("paygate.naver.com", "apis.naver.com");

    /** 일반 API 호출에서 정상 응답으로 수용하는 기본 {@code code} 집합 */
    static final Set<String> SUCCESS_ONLY = Set.of("success");

    /** 결제 취소 API에서 정상 취소 접수로 수용하는 {@code code} 집합 */
    static final Set<String> SUCCESS_OR_CANCEL_NOT_COMPLETE = Set.of("success", "cancelnotcomplete");

    private static final MediaType FORM_UTF8 =
            new MediaType("application", "x-www-form-urlencoded", StandardCharsets.UTF_8);

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private NaverPayClientSupport() {
    }

    /**
     * 동적 Base URL 오버라이드가 프로퍼티에 설정된 운영/샌드박스 Origin이거나 공식 네이버페이 HTTPS 도메인에
     * 속하며 하위 경로 접두사를 포함하지 않는지 검증합니다.
     *
     * @param baseUrlOverride 검증할 Base URL 오버라이드
     * @param properties 네이버페이 설정 프로퍼티
     * @return 후행 슬래시가 제거된 검증 완료 Base URL
     */
    static String validateBaseUrlOverride(String baseUrlOverride, NaverPayProperties properties) {
        String normalized = RestClientOptions.validateBaseUrl(baseUrlOverride);
        URI allowed = resolveAllowedOrigin(normalized, properties);
        String rawPath = allowed.getRawPath();
        if (StringUtils.hasText(rawPath) && !"/".equals(rawPath)) {
            throw new IllegalArgumentException("baseUrlOverride must not contain a path prefix");
        }
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }

    /**
     * 대상 URL이 프로퍼티의 활성·운영·샌드박스 Origin 또는 공식 네이버페이 HTTPS 도메인에 속하는지 확인합니다.
     *
     * @param candidateUrl 검증할 URL 문자열
     * @param properties 네이버페이 프로퍼티
     * @return 검증을 통과한 {@link URI}
     */
    private static URI resolveAllowedOrigin(String candidateUrl, NaverPayProperties properties) {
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
     * {@code application/x-www-form-urlencoded;charset=UTF-8} 본문과 선택적 {@code X-NaverPay-Idempotency-Key}를
     * 전송하고 응답 JSON을 검증·역직렬화합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param auth 스토어별 네이버페이 인증 헤더 전략
     * @param baseUrlOverride 동적 Base URL 오버라이드(선택)
     * @param operation 작업 식별자
     * @param formBody URL 인코딩된 폼 문자열
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @param acceptedCodes 정상 응답으로 허용할 소문자 {@code code} 집합
     * @param responseType 응답 DTO 타입
     * @param uriTemplate 호출 경로 템플릿
     * @param uriVars 경로 변수 목록
     * @param <T> 응답 DTO 제네릭 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T postForm(
            RestClient baseClient,
            ObjectMapper objectMapper,
            HttpAuth auth,
            String baseUrlOverride,
            String operation,
            String formBody,
            String idempotencyKey,
            Set<String> acceptedCodes,
            Class<T> responseType,
            String uriTemplate,
            Object... uriVars
    ) {
        RestClient client = RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
        return RestClientSupport.execute(() -> {
            ResponseEntity<byte[]> entity = client.post()
                    .uri(uriTemplate, uriVars)
                    .contentType(FORM_UTF8)
                    .headers(h -> RestClientSupport.applyHeaderIfHasText(
                            h, NaverPayAuth.IDEMPOTENCY_KEY_HEADER, idempotencyKey))
                    .body(formBody)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, errorHandler(objectMapper))
                    .toEntity(byte[].class);
            return decodeAndVerifyResponse(objectMapper, operation, entity, acceptedCodes, responseType);
        }, ex -> NaverPayTransportException.from(operation, ex));
    }

    /**
     * {@code application/json} 본문과 선택적 {@code X-NaverPay-Idempotency-Key}를 전송하고
     * 응답 JSON을 검증·역직렬화합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param auth 스토어별 네이버페이 인증 헤더 전략
     * @param baseUrlOverride 동적 Base URL 오버라이드(선택)
     * @param operation 작업 식별자
     * @param requestBody 전송할 JSON 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @param acceptedCodes 정상 응답으로 허용할 소문자 {@code code} 집합
     * @param responseType 응답 DTO 타입
     * @param uriTemplate 호출 경로 템플릿
     * @param uriVars 경로 변수 목록
     * @param <T> 응답 DTO 제네릭 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T postJson(
            RestClient baseClient,
            ObjectMapper objectMapper,
            HttpAuth auth,
            String baseUrlOverride,
            String operation,
            Object requestBody,
            String idempotencyKey,
            Set<String> acceptedCodes,
            Class<T> responseType,
            String uriTemplate,
            Object... uriVars
    ) {
        RestClient client = RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
        return RestClientSupport.execute(() -> {
            ResponseEntity<byte[]> entity = client.post()
                    .uri(uriTemplate, uriVars)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> RestClientSupport.applyHeaderIfHasText(
                            h, NaverPayAuth.IDEMPOTENCY_KEY_HEADER, idempotencyKey))
                    .body(requestBody)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, errorHandler(objectMapper))
                    .toEntity(byte[].class);
            return decodeAndVerifyResponse(objectMapper, operation, entity, acceptedCodes, responseType);
        }, ex -> NaverPayTransportException.from(operation, ex));
    }

    /**
     * HTTP {@code 2xx} 응답 바이트 배열에서 네이버페이 {@code code}를 확인해 실패 코드인 경우
     * {@link NaverPayApiException}으로 변환하고, 정상 코드면 대상 DTO로 역직렬화합니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param operation 작업명
     * @param entity 수신한 HTTP 응답 엔티티
     * @param acceptedCodes 허용되는 소문자 {@code code} 집합
     * @param responseType 목표 응답 DTO 클래스
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 DTO
     */
    private static <T> T decodeAndVerifyResponse(
            ObjectMapper objectMapper,
            String operation,
            ResponseEntity<byte[]> entity,
            Set<String> acceptedCodes,
            Class<T> responseType
    ) {
        byte[] bodyBytes = entity.getBody();
        if (bodyBytes == null || bodyBytes.length == 0) {
            throw new RestClientException("Empty response body from NaverPay during " + operation);
        }
        try {
            JsonNode root = objectMapper.readTree(bodyBytes);
            String code = root.path("code").asText("");
            if (StringUtils.hasText(code) && !acceptedCodes.contains(code.trim().toLowerCase())) {
                HttpHeaders headers = entity.getHeaders();
                String idem = headers.getFirst(NaverPayAuth.IDEMPOTENCY_KEY_HEADER);
                String rawMsg = root.path("message").asText(code);
                String maskedMsg = NaverPayMasking.MASKER.maskFreeText(rawMsg);
                String errType = root.path("error").path("type").asText(null);
                throw new NaverPayApiException(entity.getStatusCode(), code.trim(), maskedMsg, errType, idem, true);
            }
            return objectMapper.treeToValue(root, responseType);
        } catch (NaverPayApiException apiEx) {
            throw apiEx;
        } catch (IOException ioEx) {
            throw new RestClientException("Failed to deserialize NaverPay response during " + operation, ioEx);
        }
    }

    /**
     * {@link ObjectMapper}를 바인딩한 {@link RestClient.ResponseSpec.ErrorHandler}를 반환합니다.
     *
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @return 네이버페이 오류 응답 핸들러
     */
    static RestClient.ResponseSpec.ErrorHandler errorHandler(ObjectMapper objectMapper) {
        return (request, response) -> handleErrorResponse(objectMapper, request, response);
    }

    /**
     * HTTP {@code 4xx}/{@code 5xx} 응답에서 {@code X-NaverPay-Idempotency-Key} 헤더와 오류 본문을 추출해
     * {@link NaverPayApiException}을 발생시킵니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param request 실패한 HTTP 요청
     * @param response 네이버페이 오류 응답
     * @throws IOException 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     */
    static void handleErrorResponse(
            ObjectMapper objectMapper,
            HttpRequest request,
            ClientHttpResponse response
    ) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        String idem = response.getHeaders().getFirst(NaverPayAuth.IDEMPOTENCY_KEY_HEADER);
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);
        if (bodyBytes.length == 0) {
            HttpStatus resolved = HttpStatus.resolve(status.value());
            String fallbackMsg = (resolved != null) ? resolved.getReasonPhrase() : response.getStatusText();
            throw new NaverPayApiException(status, "HTTP_" + status.value(), fallbackMsg, null, idem, false);
        }
        throw parseHttpErrorException(objectMapper, response, status, bodyBytes, idem);
    }

    /**
     * 비어 있지 않은 HTTP 오류 바이트 배열을 {@link NaverPayErrorResponse}로 역직렬화하거나 마스킹 텍스트로 폴백합니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param response 네이버페이 오류 응답
     * @param status HTTP 상태 코드
     * @param bodyBytes 오류 응답 바이트 배열
     * @param idem {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 생성된 {@link NaverPayApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static NaverPayApiException parseHttpErrorException(
            ObjectMapper objectMapper,
            ClientHttpResponse response,
            HttpStatusCode status,
            byte[] bodyBytes,
            String idem
    ) throws IOException {
        String defaultCode = "HTTP_" + status.value();
        String defaultMessage = response.getStatusText();
        try {
            NaverPayErrorResponse parsed = objectMapper.readValue(bodyBytes, NaverPayErrorResponse.class);
            String code = (parsed != null && StringUtils.hasText(parsed.code()))
                    ? parsed.code().trim() : defaultCode;
            String rawMsg = (parsed != null && StringUtils.hasText(parsed.message()))
                    ? parsed.message() : defaultMessage;
            String maskedMsg = NaverPayMasking.MASKER.maskFreeText(rawMsg);
            String errType = (parsed != null && parsed.error() != null) ? parsed.error().type() : null;
            return new NaverPayApiException(status, code, maskedMsg, errType, idem, false);
        } catch (Exception ignored) {
            String masked = RestClientSupport.extractMaskedErrorText(response, bodyBytes, NaverPayMasking.MASKER);
            String msg = StringUtils.hasText(masked) ? masked : defaultMessage;
            return new NaverPayApiException(status, defaultCode, msg, null, idem, false);
        }
    }
}
