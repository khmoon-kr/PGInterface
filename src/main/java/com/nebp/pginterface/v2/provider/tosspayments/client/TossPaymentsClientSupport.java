package com.nebp.pginterface.v2.provider.tosspayments.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.provider.tosspayments.TossPaymentsMasking;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsTransportException;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsErrorResponse;
import java.io.IOException;
import java.util.function.Supplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;

/**
 * 토스페이먼츠 결제·빌링 클라이언트가 공통으로 사용하는 HTTP 실행 래핑,
 * {@code Idempotency-Key} 헤더 적용 및 오류 응답 역직렬화·마스킹 헬퍼 클래스입니다.
 */
final class TossPaymentsClientSupport {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private TossPaymentsClientSupport() {
    }

    /**
     * 토스페이먼츠 API 호출을 실행하고 네트워크·타임아웃 장애 발생 시
     * 민감정보가 마스킹된 {@link TossPaymentsTransportException}으로 변환합니다.
     *
     * @param operation 실행 중인 API 작업명
     * @param action 실제 HTTP 호출 람다
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 객체
     */
    static <T> T execute(String operation, Supplier<T> action) {
        return RestClientSupport.execute(action, ex -> TossPaymentsTransportException.from(operation, ex));
    }

    /**
     * 멱등 키가 비어 있지 않은 경우에만 요청 헤더에 {@code Idempotency-Key}를 설정합니다.
     *
     * @param headers 수정할 HTTP 요청 헤더
     * @param idempotencyKey 설정할 멱등 키 문자열(선택)
     */
    static void applyIdempotencyKey(HttpHeaders headers, String idempotencyKey) {
        RestClientSupport.applyHeaderIfHasText(headers, IDEMPOTENCY_KEY_HEADER, idempotencyKey);
    }

    /**
     * HTTP 오류 응답 본문을 {@link TossPaymentsErrorResponse}로 역직렬화하거나
     * {@link TossPaymentsMasking#MASKER}로 마스킹한 뒤 {@link TossPaymentsApiException}을 발생시킵니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param request 실패한 HTTP 요청
     * @param response 토스페이먼츠 오류 응답
     * @throws IOException 응답 본문 읽기 중 I/O 오류가 발생한 경우
     * @throws TossPaymentsApiException 변환된 토스페이먼츠 API 예외
     */
    static void handleErrorResponse(
            ObjectMapper objectMapper,
            HttpRequest request,
            ClientHttpResponse response
    ) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);

        String errorCode = "HTTP_" + status.value();
        String errorMessage = response.getStatusText();

        if (bodyBytes.length > 0) {
            try {
                TossPaymentsErrorResponse errorResponse =
                        objectMapper.readValue(bodyBytes, TossPaymentsErrorResponse.class);
                if (errorResponse != null) {
                    if (StringUtils.hasText(errorResponse.code())) {
                        errorCode = errorResponse.code();
                    }
                    if (StringUtils.hasText(errorResponse.message())) {
                        errorMessage = errorResponse.message();
                    }
                }
            } catch (Exception ignored) {
                String masked = RestClientSupport.extractMaskedErrorText(
                        response, bodyBytes, TossPaymentsMasking.MASKER);
                if (StringUtils.hasText(masked)) {
                    errorMessage = masked;
                }
            }
        }

        throw new TossPaymentsApiException(status, errorCode, errorMessage);
    }
}
