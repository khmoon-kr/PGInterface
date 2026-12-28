package com.nebp.pginterface.v2.provider.checkoutcom.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.checkoutcom.CheckoutComMasking;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComProperties;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComApiException;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComTransportException;
import com.nebp.pginterface.v2.provider.checkoutcom.response.CheckoutComErrorResponse;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 체크아웃닷컴(Checkout.com) 세션·결제 클라이언트가 공통으로 사용하는 동적 {@link BearerAuth} 및
 * 운영/샌드박스·테넌트 서브도메인 Base URL 검증, {@code Cko-Idempotency-Key} 헤더 설정, 전송 예외 래핑 및
 * 오류 응답 파싱 헬퍼 클래스입니다.
 */
final class CheckoutComClientSupport {

    /** 체크아웃닷컴 공식 멱등성 요청 헤더 이름 */
    static final String IDEMPOTENCY_KEY_HEADER = "Cko-Idempotency-Key";

    /** 체크아웃닷컴 응답 요청 추적 헤더 이름 */
    static final String REQUEST_ID_HEADER = "Cko-Request-Id";

    /** 테넌트 서브도메인 오버라이드 시 허용되는 체크아웃닷컴 공식 HTTPS 도메인 집합 */
    static final Set<String> ALLOWED_HTTPS_DOMAINS = Set.of(
            "api.checkout.com",
            "api.sandbox.checkout.com"
    );

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private CheckoutComClientSupport() {
    }

    /**
     * 스토어별 동적 Base URL 오버라이드가 프로퍼티에 설정된 운영/샌드박스 URL과 동일 Origin이거나
     * 체크아웃닷컴 공식 HTTPS 도메인({@code https://*.api.checkout.com},
     * {@code https://*.api.sandbox.checkout.com})에 속하고 루트 경로만 포함하는지 검증합니다.
     *
     * @param baseUrlOverride 검증할 스토어별 Base URL
     * @param properties 체크아웃닷컴 프로퍼티
     * @return 후행 슬래시가 제거된 안전한 Base URL 문자열
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     */
    static String validateBaseUrlOverride(String baseUrlOverride, CheckoutComProperties properties) {
        String normalized = RestClientOptions.validateBaseUrl(baseUrlOverride);
        URI allowed;
        try {
            allowed = ActionUriValidator.requireAllowedUri(
                    normalized, properties.activeBaseUrl(), ALLOWED_HTTPS_DOMAINS, "baseUrlOverride");
        } catch (IllegalArgumentException primaryEx) {
            allowed = null;
            for (String altBase : List.of(properties.baseUrl(), properties.sandboxBaseUrl())) {
                try {
                    allowed = ActionUriValidator.requireAllowedUri(
                            normalized, altBase, ALLOWED_HTTPS_DOMAINS, "baseUrlOverride");
                    break;
                } catch (IllegalArgumentException ignored) {
                    // try next configured origin
                }
            }
            if (allowed == null) {
                throw primaryEx;
            }
        }
        String rawPath = allowed.getRawPath();
        if (StringUtils.hasText(rawPath) && !"/".equals(rawPath)) {
            throw new IllegalArgumentException("baseUrlOverride must not contain a path prefix");
        }
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }

    /**
     * 기반 {@link RestClient}에 스토어별 {@link BearerAuth}와 선택적 테넌트 Base URL을 적용한
     * 요청 전용 {@link RestClient} 뷰를 파생합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Bearer 인증 정보(필수)
     * @param baseUrlOverride 검증된 테넌트 Base URL 오버라이드({@code null}이면 기본 URL 사용)
     * @return 인증 및 Base URL이 적용된 {@link RestClient}
     */
    static RestClient prepareClient(RestClient baseClient, BearerAuth auth, String baseUrlOverride) {
        return RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
    }

    /**
     * {@code idempotencyKey}가 비어 있지 않은 경우에만 제어문자를 검증한 뒤
     * {@code Cko-Idempotency-Key} 헤더를 설정합니다.
     *
     * @param headers 대상 HTTP 헤더
     * @param idempotencyKey 멱등 키 문자열(선택)
     */
    static void applyIdempotencyKey(HttpHeaders headers, String idempotencyKey) {
        RestClientSupport.applyHeaderIfHasText(headers, IDEMPOTENCY_KEY_HEADER, idempotencyKey);
    }

    /**
     * 체크아웃닷컴 API 호출을 실행하고 타임아웃·네트워크 장애 발생 시 민감정보가 마스킹된
     * {@link CheckoutComTransportException}으로 변환합니다.
     *
     * @param operation 실행 중인 API 작업명
     * @param action 실제 HTTP 호출 람다
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T execute(String operation, Supplier<T> action) {
        return RestClientSupport.execute(action, ex -> CheckoutComTransportException.from(operation, ex));
    }

    /**
     * {@link ObjectMapper}를 바인딩한 체크아웃닷컴 전용 오류 응답 핸들러를 반환합니다.
     *
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @return {@link RestClient.ResponseSpec.ErrorHandler} 인스턴스
     */
    static RestClient.ResponseSpec.ErrorHandler errorHandler(ObjectMapper objectMapper) {
        return (request, response) -> handleErrorResponse(objectMapper, request, response);
    }

    /**
     * HTTP {@code 4xx}/{@code 5xx} 오류 응답에서 {@code Cko-Request-Id} 헤더와
     * {@link CheckoutComErrorResponse}를 추출해 {@link CheckoutComApiException}을 발생시킵니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param request 실패한 HTTP 요청
     * @param response 체크아웃닷컴 오류 응답
     * @throws IOException 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     */
    static void handleErrorResponse(
            ObjectMapper objectMapper,
            HttpRequest request,
            ClientHttpResponse response
    ) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        String headerRequestId = response.getHeaders().getFirst(REQUEST_ID_HEADER);
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);
        if (bodyBytes.length == 0) {
            throw new CheckoutComApiException(
                    status, "HTTP_" + status.value(), response.getStatusText(), headerRequestId, List.of());
        }
        throw parseErrorException(objectMapper, response, status, bodyBytes, headerRequestId);
    }

    /**
     * 비어 있지 않은 오류 응답 바이트 배열을 {@link CheckoutComErrorResponse}로 역직렬화하거나
     * 마스킹된 텍스트로 폴백해 {@link CheckoutComApiException}을 생성합니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param response 체크아웃닷컴 오류 응답
     * @param status HTTP 상태 코드
     * @param bodyBytes 오류 응답 바이트 배열
     * @param headerRequestId {@code Cko-Request-Id} 헤더 값(선택)
     * @return 생성된 {@link CheckoutComApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static CheckoutComApiException parseErrorException(
            ObjectMapper objectMapper,
            ClientHttpResponse response,
            HttpStatusCode status,
            byte[] bodyBytes,
            String headerRequestId
    ) throws IOException {
        String defaultCode = "HTTP_" + status.value();
        String defaultMessage = response.getStatusText();
        try {
            CheckoutComErrorResponse parsed =
                    objectMapper.readValue(bodyBytes, CheckoutComErrorResponse.class);
            if (parsed == null || (!StringUtils.hasText(parsed.errorType()) && parsed.errorCodes().isEmpty())) {
                return fallbackApiException(response, status, bodyBytes, headerRequestId, defaultCode, defaultMessage);
            }
            String code = StringUtils.hasText(parsed.errorType()) ? parsed.errorType() : defaultCode;
            List<String> codes = parsed.errorCodes();
            String requestId = StringUtils.hasText(parsed.requestId()) ? parsed.requestId() : headerRequestId;
            String rawSummary = !codes.isEmpty() ? String.join(", ", codes) : code;
            String maskedSummary = CheckoutComMasking.MASKER.maskFreeText(rawSummary);
            return new CheckoutComApiException(status, code, maskedSummary, requestId, codes);
        } catch (Exception ignored) {
            return fallbackApiException(response, status, bodyBytes, headerRequestId, defaultCode, defaultMessage);
        }
    }

    /**
     * 비정형 오류 본문을 마스킹된 텍스트로 추출해 폴백 {@link CheckoutComApiException}을 생성합니다.
     *
     * @param response 체크아웃닷컴 오류 응답
     * @param status HTTP 상태 코드
     * @param bodyBytes 오류 응답 바이트 배열
     * @param headerRequestId {@code Cko-Request-Id} 헤더 값(선택)
     * @param defaultCode 기본 오류 코드
     * @param defaultMessage 기본 상태 텍스트
     * @return 생성된 폴백 {@link CheckoutComApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static CheckoutComApiException fallbackApiException(
            ClientHttpResponse response,
            HttpStatusCode status,
            byte[] bodyBytes,
            String headerRequestId,
            String defaultCode,
            String defaultMessage
    ) throws IOException {
        String masked = RestClientSupport.extractMaskedErrorText(response, bodyBytes, CheckoutComMasking.MASKER);
        String message = StringUtils.hasText(masked) ? masked : defaultMessage;
        return new CheckoutComApiException(status, defaultCode, message, headerRequestId, List.of());
    }
}
