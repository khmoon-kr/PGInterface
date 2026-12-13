package com.nebp.pginterface.v2.provider.tosspayments.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import org.springframework.http.HttpStatusCode;

/**
 * 토스페이먼츠 REST API 호출 중 HTTP 4xx 또는 5xx 오류 응답을 수신했을 때 발생하는 예외입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속해 HTTP 상태 코드와 토스페이먼츠 응답 본문의
 * {@code code}·{@code message}를 보존하며, {@link #matches(TossPaymentsErrorCode)}를 통해
 * 상위 애플리케이션이 에러 코드별 후속 처리를 분기할 수 있게 합니다.
 */
public class TossPaymentsApiException extends ExternalApiException {

    /**
     * HTTP 상태 코드와 토스페이먼츠 에러 코드·메시지를 담아 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 토스페이먼츠 에러 코드(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 상세 메시지
     */
    public TossPaymentsApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        super(
                "TossPayments API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
    }

    /**
     * 예외의 에러 코드가 지정한 {@link TossPaymentsErrorCode}와 일치하는지 비교합니다.
     *
     * @param code 비교할 {@link TossPaymentsErrorCode}
     * @return 일치하면 {@code true}
     */
    public boolean matches(TossPaymentsErrorCode code) {
        return code != null && code.name().equals(getErrorCode());
    }
}
