package com.nebp.pginterface.v2.provider.stripe.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.provider.stripe.StripeMasking;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeApiException;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeTransportException;
import com.nebp.pginterface.v2.provider.stripe.model.StripeErrorDetail;
import com.nebp.pginterface.v2.provider.stripe.response.StripeErrorResponse;
import java.io.IOException;
import java.util.function.Supplier;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 스트라이프(Stripe) {@link StripePaymentIntentClient} 및 {@link StripePaymentMethodClient}가
 * 공통으로 사용하는 Form-UrlEncoded {@code POST} / JSON {@code GET} 실행, {@code Idempotency-Key} 적용,
 * {@code Request-Id} 추출 및 {@link StripeErrorResponse} 파싱·마스킹 헬퍼 클래스입니다.
 */
final class StripeClientSupport {

    static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    static final String REQUEST_ID_HEADER = "Request-Id";

    /**
     * 내부 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private StripeClientSupport() {
    }

    /**
     * 스트라이프 API 호출을 실행하고 타임아웃·네트워크 장애 발생 시 민감정보가 마스킹된
     * {@link StripeTransportException}으로 변환합니다.
     *
     * @param operation 실행 중인 API 작업명
     * @param action 실제 HTTP 호출 람다
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T execute(String operation, Supplier<T> action) {
        return RestClientSupport.execute(action, ex -> StripeTransportException.from(operation, ex));
    }

    /**
     * 동적 {@link HttpAuth}(단일 스토어 {@code BearerAuth} 또는 Connect {@code Stripe-Account} 조합)와
     * 선택적 {@code Idempotency-Key} 헤더를 적용해 {@code application/x-www-form-urlencoded} {@code POST}를 실행합니다.
     *
     * @param restClient 기반 {@link RestClient}
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @param auth 요청 단위 인증 전략(필수)
     * @param operation 실행 작업명
     * @param formData 폼 인코딩 파라미터 맵
     * @param idempotencyKey 선택적 {@code Idempotency-Key} 헤더 값
     * @param responseType 응답 레코드 클래스
     * @param uriTemplate 호출 URI 템플릿
     * @param uriVars 검증 완료된 URI 경로 변수 목록
     * @param <T> 응답 레코드 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T postForm(
            RestClient restClient,
            ObjectMapper objectMapper,
            HttpAuth auth,
            String operation,
            MultiValueMap<String, String> formData,
            String idempotencyKey,
            Class<T> responseType,
            String uriTemplate,
            Object... uriVars
    ) {
        RestClient authenticated = RestClientFactory.withAuth(restClient, auth);
        return execute(operation, () -> authenticated.post()
                .uri(uriTemplate, uriVars)
                .headers(headers -> RestClientSupport.applyHeaderIfHasText(
                        headers, IDEMPOTENCY_KEY_HEADER, idempotencyKey))
                .body(formData)
                .retrieve()
                .onStatus(HttpStatusCode::isError, errorHandler(objectMapper))
                .body(responseType));
    }

    /**
     * 동적 {@link HttpAuth}를 적용해 스트라이프 단건 리소스 조회 {@code GET} 요청을 실행합니다.
     *
     * @param restClient 기반 {@link RestClient}
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @param auth 요청 단위 인증 전략(필수)
     * @param operation 실행 작업명
     * @param responseType 응답 레코드 클래스
     * @param uriTemplate 호출 URI 템플릿
     * @param uriVars 검증 완료된 URI 경로 변수 목록
     * @param <T> 응답 레코드 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T getJson(
            RestClient restClient,
            ObjectMapper objectMapper,
            HttpAuth auth,
            String operation,
            Class<T> responseType,
            String uriTemplate,
            Object... uriVars
    ) {
        RestClient authenticated = RestClientFactory.withAuth(restClient, auth);
        return execute(operation, () -> authenticated.get()
                .uri(uriTemplate, uriVars)
                .retrieve()
                .onStatus(HttpStatusCode::isError, errorHandler(objectMapper))
                .body(responseType));
    }

    /**
     * {@link ObjectMapper}를 바인딩한 스트라이프 전용 오류 응답 핸들러를 반환합니다.
     *
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @return {@link RestClient.ResponseSpec.ErrorHandler} 인스턴스
     */
    static RestClient.ResponseSpec.ErrorHandler errorHandler(ObjectMapper objectMapper) {
        return (request, response) -> handleErrorResponse(objectMapper, request, response);
    }

    /**
     * HTTP {@code 4xx}/{@code 5xx} 오류 응답에서 {@code Request-Id} 헤더와 {@link StripeErrorResponse}를 추출해
     * {@link StripeApiException}을 발생시킵니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param request 실패한 HTTP 요청
     * @param response 스트라이프 오류 응답
     * @throws IOException 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     * @throws StripeApiException 변환된 스트라이프 API 예외
     */
    static void handleErrorResponse(
            ObjectMapper objectMapper,
            HttpRequest request,
            ClientHttpResponse response
    ) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        String requestId = response.getHeaders().getFirst(REQUEST_ID_HEADER);
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);
        if (bodyBytes.length == 0) {
            throw new StripeApiException(status, "HTTP_" + status.value(), response.getStatusText(), requestId, null);
        }
        throw parseErrorException(objectMapper, response, status, requestId, bodyBytes);
    }

    /**
     * 비어 있지 않은 오류 응답 바이트 배열을 {@link StripeErrorResponse}로 역직렬화하거나
     * 마스킹된 텍스트로 폴백해 {@link StripeApiException}을 생성합니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param response 스트라이프 오류 응답
     * @param status HTTP 상태 코드
     * @param requestId 응답 {@code Request-Id} 헤더 값
     * @param bodyBytes 오류 응답 바이트 배열
     * @return 생성된 {@link StripeApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static StripeApiException parseErrorException(
            ObjectMapper objectMapper,
            ClientHttpResponse response,
            HttpStatusCode status,
            String requestId,
            byte[] bodyBytes
    ) throws IOException {
        String defaultCode = "HTTP_" + status.value();
        try {
            StripeErrorResponse parsed = objectMapper.readValue(bodyBytes, StripeErrorResponse.class);
            StripeErrorDetail detail = (parsed != null) ? parsed.error() : null;
            if (detail == null) {
                return fallbackApiException(response, status, requestId, bodyBytes, defaultCode);
            }
            String code = resolveErrorCode(detail, defaultCode);
            String message = StringUtils.hasText(detail.message())
                    ? detail.message()
                    : response.getStatusText();
            return new StripeApiException(status, code, message, requestId, detail);
        } catch (Exception ignored) {
            return fallbackApiException(response, status, requestId, bodyBytes, defaultCode);
        }
    }

    /**
     * {@link StripeErrorDetail}에서 우선순위({@code code} → {@code type} → {@code defaultCode})로
     * 대표 에러 코드를 결정합니다.
     *
     * @param detail 파싱된 오류 상세
     * @param defaultCode 폴백 HTTP 상태 코드 문자열
     * @return 결정된 에러 코드
     */
    private static String resolveErrorCode(StripeErrorDetail detail, String defaultCode) {
        if (StringUtils.hasText(detail.code())) {
            return detail.code();
        }
        if (StringUtils.hasText(detail.type())) {
            return detail.type();
        }
        return defaultCode;
    }

    /**
     * 비정형 오류 본문을 마스킹된 텍스트로 추출해 폴백 {@link StripeApiException}을 생성합니다.
     *
     * @param response 스트라이프 오류 응답
     * @param status HTTP 상태 코드
     * @param requestId 응답 {@code Request-Id} 헤더 값
     * @param bodyBytes 오류 응답 바이트 배열
     * @param defaultCode 기본 오류 코드
     * @return 폴백 {@link StripeApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static StripeApiException fallbackApiException(
            ClientHttpResponse response,
            HttpStatusCode status,
            String requestId,
            byte[] bodyBytes,
            String defaultCode
    ) throws IOException {
        String masked = RestClientSupport.extractMaskedErrorText(response, bodyBytes, StripeMasking.MASKER);
        String message = StringUtils.hasText(masked) ? masked : response.getStatusText();
        return new StripeApiException(status, defaultCode, message, requestId, null);
    }
}
