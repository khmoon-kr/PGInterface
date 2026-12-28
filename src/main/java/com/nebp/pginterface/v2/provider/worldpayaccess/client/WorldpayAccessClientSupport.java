package com.nebp.pginterface.v2.provider.worldpayaccess.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.worldpayaccess.WorldpayAccessMasking;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessTransportException;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValidationErrorDetail;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessErrorResponse;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 월드페이 엑세스(Worldpay Access) 결제·사후관리 클라이언트가 공통으로 사용하는
 * 운영/샌드박스 동적 Base URL 및 HATEOAS 액션 URI 검증, 동적 {@link BasicAuth} 적용,
 * 전송 예외 래핑 및 오류 응답 파싱 헬퍼 클래스입니다.
 */
final class WorldpayAccessClientSupport {

    /** 월드페이 엑세스 공식 엔드포인트 및 HATEOAS 액션 링크가 속하는 허용 HTTPS 도메인 집합 */
    static final Set<String> ALLOWED_HTTPS_DOMAINS = Set.of("access.worldpay.com");

    /** 월드페이 응답 상관관계 추적 헤더 이름 */
    static final String WP_CORRELATION_ID_HEADER = "WP-CorrelationId";

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayAccessClientSupport() {
    }

    /**
     * 스토어별 동적 Base URL 오버라이드가 프로퍼티에 설정된 운영/샌드박스 URL과 동일 Origin이거나
     * 공식 {@code *.access.worldpay.com} HTTPS 도메인에 속하고 루트 경로만 포함하는지 검증합니다.
     *
     * @param baseUrlOverride 검증할 Base URL 오버라이드
     * @param properties 월드페이 엑세스 프로퍼티
     * @return 후행 슬래시가 제거된 검증 완료 Base URL
     */
    static String validateBaseUrlOverride(String baseUrlOverride, WorldpayAccessProperties properties) {
        String normalized = RestClientOptions.validateBaseUrl(baseUrlOverride);
        URI allowed = resolveActionUri(normalized, properties.activeBaseUrl(), properties, "baseUrlOverride");
        String rawPath = allowed.getRawPath();
        if (StringUtils.hasText(rawPath) && !"/".equals(rawPath)) {
            throw new IllegalArgumentException("baseUrlOverride must not contain a path prefix");
        }
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }

    /**
     * 기반 {@link RestClient}에 스토어별 {@link BasicAuth}와 선택적 Base URL 오버라이드를 적용한 뷰를 반환합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Basic 인증 정보
     * @param baseUrlOverride 검증된 Base URL 오버라이드({@code null}이면 기본 URL 유지)
     * @return 인증 및 대상 URL이 적용된 {@link RestClient}
     */
    static RestClient prepareClient(RestClient baseClient, BasicAuth auth, String baseUrlOverride) {
        return RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
    }

    /**
     * HATEOAS 액션 링크(또는 대상 URL)가 현재 활성 URL, 프로퍼티에 설정된 운영/샌드박스 URL,
     * 또는 공식 {@code *.access.worldpay.com} HTTPS 도메인에 속하는지 검증한 뒤 {@link URI}를 반환합니다.
     *
     * @param actionHref 검증할 HATEOAS 액션 링크 또는 대상 URL 문자열
     * @param activeBaseUrl 현재 클라이언트 뷰의 우선 기준 Base URL
     * @param properties 운영·샌드박스 URL을 보유한 월드페이 엑세스 프로퍼티
     * @param fieldName 예외 메시지에 표기할 파라미터명
     * @return 검증을 통과한 {@link URI}
     */
    static URI resolveActionUri(
            String actionHref,
            String activeBaseUrl,
            WorldpayAccessProperties properties,
            String fieldName
    ) {
        try {
            return ActionUriValidator.requireAllowedUri(actionHref, activeBaseUrl, ALLOWED_HTTPS_DOMAINS, fieldName);
        } catch (IllegalArgumentException primaryEx) {
            if (properties != null && StringUtils.hasText(actionHref) && !actionHref.trim().startsWith("/")) {
                for (String altBase : List.of(properties.baseUrl(), properties.sandboxBaseUrl())) {
                    if (!altBase.equals(activeBaseUrl)) {
                        try {
                            return ActionUriValidator.requireAllowedUri(
                                    actionHref, altBase, ALLOWED_HTTPS_DOMAINS, fieldName);
                        } catch (IllegalArgumentException ignored) {
                            // 다음 설정 Origin 시도
                        }
                    }
                }
            }
            throw primaryEx;
        }
    }

    /**
     * 월드페이 엑세스 API 호출을 실행하고 네트워크·타임아웃 장애 발생 시
     * 민감정보가 마스킹된 {@link WorldpayAccessTransportException}으로 변환합니다.
     *
     * @param operation 실행 중인 API 작업명
     * @param action 실제 HTTP 호출 람다
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 객체
     */
    static <T> T execute(String operation, Supplier<T> action) {
        return RestClientSupport.execute(action, ex -> WorldpayAccessTransportException.from(operation, ex));
    }

    /**
     * HATEOAS {@code self} 링크에 대해 동적 {@link BasicAuth}와 URI 검증을 적용해 {@code GET} 요청을 실행합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Basic 인증 정보
     * @param actionHref 호출할 HATEOAS 링크 URL
     * @param activeBaseUrl 활성 기준 URL
     * @param properties 월드페이 엑세스 프로퍼티
     * @param hrefFieldName 링크 인자 이름
     * @param operation 작업 식별자
     * @param objectMapper 오류 파싱용 {@link ObjectMapper}
     * @param responseType 응답 DTO 클래스
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T getAction(
            RestClient baseClient,
            BasicAuth auth,
            String actionHref,
            String activeBaseUrl,
            WorldpayAccessProperties properties,
            String hrefFieldName,
            String operation,
            ObjectMapper objectMapper,
            Class<T> responseType
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(baseClient, auth);
        URI targetUri = resolveActionUri(actionHref, activeBaseUrl, properties, hrefFieldName);
        return execute(operation, () -> authenticatedClient.get()
                .uri(targetUri)
                .retrieve()
                .onStatus(HttpStatusCode::isError, errorHandler(objectMapper))
                .body(responseType));
    }

    /**
     * 본문이 없는 HATEOAS 액션 링크에 대해 동적 {@link BasicAuth}와 URI 검증을 적용해 {@code POST} 요청을 실행합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Basic 인증 정보
     * @param actionHref 호출할 HATEOAS 액션 링크 URL
     * @param activeBaseUrl 활성 기준 URL
     * @param properties 월드페이 엑세스 프로퍼티
     * @param hrefFieldName 액션 링크 인자 이름
     * @param operation 작업 식별자
     * @param objectMapper 오류 파싱용 {@link ObjectMapper}
     * @param responseType 응답 DTO 클래스
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T postEmptyAction(
            RestClient baseClient,
            BasicAuth auth,
            String actionHref,
            String activeBaseUrl,
            WorldpayAccessProperties properties,
            String hrefFieldName,
            String operation,
            ObjectMapper objectMapper,
            Class<T> responseType
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(baseClient, auth);
        URI targetUri = resolveActionUri(actionHref, activeBaseUrl, properties, hrefFieldName);
        return execute(operation, () -> authenticatedClient.post()
                .uri(targetUri)
                .retrieve()
                .onStatus(HttpStatusCode::isError, errorHandler(objectMapper))
                .body(responseType));
    }

    /**
     * JSON 요청 본문을 동반하는 HATEOAS 액션 링크에 대해 동적 {@link BasicAuth}, URI 검증 및
     * 본문 {@code null} 검증을 수행한 뒤 {@code POST} 요청을 실행합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Basic 인증 정보
     * @param actionHref 호출할 HATEOAS 액션 링크 URL
     * @param activeBaseUrl 활성 기준 URL
     * @param properties 월드페이 엑세스 프로퍼티
     * @param hrefFieldName 액션 링크 인자 이름
     * @param requestBody 전송할 JSON 요청 DTO(필수)
     * @param operation 작업 식별자
     * @param objectMapper 오류 파싱용 {@link ObjectMapper}
     * @param responseType 응답 DTO 클래스
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T postJsonAction(
            RestClient baseClient,
            BasicAuth auth,
            String actionHref,
            String activeBaseUrl,
            WorldpayAccessProperties properties,
            String hrefFieldName,
            Object requestBody,
            String operation,
            ObjectMapper objectMapper,
            Class<T> responseType
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(baseClient, auth);
        URI targetUri = resolveActionUri(actionHref, activeBaseUrl, properties, hrefFieldName);
        Objects.requireNonNull(requestBody, "request must not be null");
        return execute(operation, () -> authenticatedClient.post()
                .uri(targetUri)
                .body(requestBody)
                .retrieve()
                .onStatus(HttpStatusCode::isError, errorHandler(objectMapper))
                .body(responseType));
    }

    /**
     * {@link ObjectMapper}를 바인딩한 {@link RestClient.ResponseSpec.ErrorHandler}를 반환합니다.
     *
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @return 월드페이 엑세스 오류 응답 핸들러
     */
    static RestClient.ResponseSpec.ErrorHandler errorHandler(ObjectMapper objectMapper) {
        return (request, response) -> handleErrorResponse(objectMapper, request, response);
    }

    /**
     * HTTP 오류 응답에서 {@code WP-CorrelationId} 헤더와 {@link WorldpayAccessErrorResponse}를 추출해
     * {@link WorldpayAccessApiException}을 발생시킵니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param request 실패한 HTTP 요청
     * @param response 월드페이 오류 응답
     * @throws IOException 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     */
    static void handleErrorResponse(
            ObjectMapper objectMapper,
            HttpRequest request,
            ClientHttpResponse response
    ) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        String correlationId = response.getHeaders().getFirst(WP_CORRELATION_ID_HEADER);
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);
        if (bodyBytes.length == 0) {
            throw new WorldpayAccessApiException(
                    status, "HTTP_" + status.value(), response.getStatusText(), correlationId, List.of());
        }
        throw parseErrorException(objectMapper, response, status, bodyBytes, correlationId);
    }

    /**
     * 비어 있지 않은 오류 응답 바이트 배열을 JSON으로 역직렬화하거나 마스킹된 텍스트로 폴백합니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param response 월드페이 오류 응답
     * @param status HTTP 상태 코드
     * @param bodyBytes 오류 응답 바이트 배열
     * @param correlationId {@code WP-CorrelationId} 헤더 값(선택)
     * @return 생성된 {@link WorldpayAccessApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static WorldpayAccessApiException parseErrorException(
            ObjectMapper objectMapper,
            ClientHttpResponse response,
            HttpStatusCode status,
            byte[] bodyBytes,
            String correlationId
    ) throws IOException {
        String defaultCode = "HTTP_" + status.value();
        String defaultMessage = response.getStatusText();
        try {
            WorldpayAccessErrorResponse parsed =
                    objectMapper.readValue(bodyBytes, WorldpayAccessErrorResponse.class);
            String code = (parsed != null && StringUtils.hasText(parsed.errorName()))
                    ? parsed.errorName() : defaultCode;
            String message = (parsed != null && StringUtils.hasText(parsed.message()))
                    ? parsed.message() : defaultMessage;
            List<WorldpayAccessValidationErrorDetail> details =
                    (parsed != null && parsed.validationErrors() != null)
                            ? parsed.validationErrors() : List.of();
            return new WorldpayAccessApiException(status, code, message, correlationId, details);
        } catch (Exception ignored) {
            String masked = RestClientSupport.extractMaskedErrorText(
                    response, bodyBytes, WorldpayAccessMasking.MASKER);
            String message = StringUtils.hasText(masked) ? masked : defaultMessage;
            return new WorldpayAccessApiException(status, defaultCode, message, correlationId, List.of());
        }
    }
}
