package com.nebp.pginterface.v2.provider.omise.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.provider.omise.OmiseMasking;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseApiException;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseTransportException;
import com.nebp.pginterface.v2.provider.omise.response.OmiseErrorResponse;
import java.io.IOException;
import java.util.function.Supplier;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 오미세(Omise) 결제·고객 클라이언트가 공통으로 사용하는 전송 예외 래핑 및
 * {@link OmiseErrorResponse} 파싱·마스킹 헬퍼 클래스입니다.
 */
final class OmiseClientSupport {

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private OmiseClientSupport() {
    }

    /**
     * 오미세 API 호출을 실행하고 타임아웃·네트워크 장애 발생 시 민감정보가 마스킹된
     * {@link OmiseTransportException}으로 변환합니다.
     *
     * @param operation 실행 중인 API 작업명
     * @param action 실제 HTTP 호출 람다
     * @param <T> 응답 DTO 타입
     * @return 역직렬화된 응답 DTO
     */
    static <T> T execute(String operation, Supplier<T> action) {
        return RestClientSupport.execute(action, ex -> OmiseTransportException.from(operation, ex));
    }

    /**
     * {@link ObjectMapper}를 바인딩한 오미세 전용 오류 응답 핸들러를 반환합니다.
     *
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @return {@link RestClient.ResponseSpec.ErrorHandler} 인스턴스
     */
    static RestClient.ResponseSpec.ErrorHandler errorHandler(ObjectMapper objectMapper) {
        return (request, response) -> handleErrorResponse(objectMapper, request, response);
    }

    /**
     * HTTP {@code 4xx}/{@code 5xx} 오류 응답에서 {@link OmiseErrorResponse}를 추출하고
     * 시크릿 키·토큰 등을 마스킹해 {@link OmiseApiException}을 발생시킵니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param request 실패한 HTTP 요청
     * @param response 오미세 오류 응답
     * @throws IOException 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     * @throws OmiseApiException 변환된 오미세 API 예외
     */
    static void handleErrorResponse(
            ObjectMapper objectMapper,
            HttpRequest request,
            ClientHttpResponse response
    ) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);
        if (bodyBytes.length == 0) {
            throw new OmiseApiException(status, "HTTP_" + status.value(), response.getStatusText(), null);
        }
        throw parseErrorException(objectMapper, response, status, bodyBytes);
    }

    /**
     * 비어 있지 않은 오류 응답 바이트 배열을 {@link OmiseErrorResponse}로 역직렬화하거나
     * 마스킹된 텍스트로 폴백해 {@link OmiseApiException}을 생성합니다.
     *
     * @param objectMapper JSON 파싱용 {@link ObjectMapper}
     * @param response 오미세 오류 응답
     * @param status HTTP 상태 코드
     * @param bodyBytes 오류 응답 바이트 배열
     * @return 생성된 {@link OmiseApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static OmiseApiException parseErrorException(
            ObjectMapper objectMapper,
            ClientHttpResponse response,
            HttpStatusCode status,
            byte[] bodyBytes
    ) throws IOException {
        String defaultCode = "HTTP_" + status.value();
        String defaultMessage = response.getStatusText();
        try {
            OmiseErrorResponse parsed = objectMapper.readValue(bodyBytes, OmiseErrorResponse.class);
            if (parsed == null || !hasErrorFields(parsed)) {
                return fallbackApiException(response, status, bodyBytes, defaultCode, defaultMessage);
            }
            String code = StringUtils.hasText(parsed.code()) ? parsed.code() : defaultCode;
            String rawMessage = StringUtils.hasText(parsed.message()) ? parsed.message() : parsed.error();
            String message = StringUtils.hasText(rawMessage)
                    ? OmiseMasking.MASKER.maskFreeText(rawMessage)
                    : defaultMessage;
            return new OmiseApiException(status, code, message, parsed.location());
        } catch (Exception ignored) {
            return fallbackApiException(response, status, bodyBytes, defaultCode, defaultMessage);
        }
    }

    /**
     * 파싱된 오류 객체에 의미 있는 코드 또는 메시지 필드가 포함되어 있는지 확인합니다.
     *
     * @param parsed 역직렬화된 {@link OmiseErrorResponse}
     * @return 코드·메시지·에러 필드 중 하나라도 비어 있지 않으면 {@code true}
     */
    private static boolean hasErrorFields(OmiseErrorResponse parsed) {
        return StringUtils.hasText(parsed.code())
                || StringUtils.hasText(parsed.message())
                || StringUtils.hasText(parsed.error());
    }

    /**
     * 비정형 오류 본문을 마스킹된 텍스트로 추출해 폴백 {@link OmiseApiException}을 생성합니다.
     *
     * @param response 오미세 오류 응답
     * @param status HTTP 상태 코드
     * @param bodyBytes 오류 응답 바이트 배열
     * @param defaultCode 기본 오류 코드
     * @param defaultMessage 기본 상태 텍스트
     * @return 폴백 {@link OmiseApiException}
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    private static OmiseApiException fallbackApiException(
            ClientHttpResponse response,
            HttpStatusCode status,
            byte[] bodyBytes,
            String defaultCode,
            String defaultMessage
    ) throws IOException {
        String masked = RestClientSupport.extractMaskedErrorText(response, bodyBytes, OmiseMasking.MASKER);
        String message = StringUtils.hasText(masked) ? masked : defaultMessage;
        return new OmiseApiException(status, defaultCode, message, null);
    }
}
