package com.nebp.pginterface.v2.core.exception;

import org.springframework.http.HttpStatusCode;

/**
 * 외부 결제·서비스 공급사({@code v2.provider.*}) 서버가 HTTP {@code 4xx} 또는 {@code 5xx}
 * 오류 응답을 반환했을 때 발생하는 공통 API 예외의 기본 클래스입니다.
 *
 * <p>상위 애플리케이션(페이먼트·배치·어드민)이 HTTP 상태 코드와 공급사 원시 에러 코드·메시지를
 * 기반으로 비즈니스 예외 변환, 멱등 조회, 수동 환불 또는 재시도 여부를 판단할 수 있게 합니다.
 */
public class ProviderApiException extends RuntimeException {

    private final HttpStatusCode httpStatus;
    private final String errorCode;
    private final String errorMessage;

    /**
     * 예외 상세 메시지와 공급사 HTTP 상태 코드, 원시 에러 코드 및 메시지를 담아 예외를 생성합니다.
     *
     * @param message 로깅·디버깅용 예외 전체 메시지
     * @param httpStatus 공급사 응답 HTTP 상태 코드
     * @param errorCode 공급사 원시 에러 코드(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 상세 메시지
     */
    protected ProviderApiException(
            String message,
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage
    ) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    /**
     * 외부 공급사가 반환한 HTTP 상태 코드를 반환합니다.
     *
     * @return HTTP 상태 코드
     */
    public HttpStatusCode getHttpStatus() {
        return httpStatus;
    }

    /**
     * 외부 공급사가 반환한 원시 에러 코드를 반환합니다.
     *
     * @return 에러 코드 문자열
     */
    public String getErrorCode() {
        return errorCode;
    }

    /**
     * 마스킹된 공급사 오류 상세 메시지를 반환합니다.
     *
     * @return 오류 메시지 문자열
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * HTTP 상태 코드가 {@code 4xx} 클라이언트 오류 범주인지 판별합니다.
     *
     * @return {@code 4xx} 상태이면 {@code true}
     */
    public boolean is4xxClientError() {
        return httpStatus != null && httpStatus.is4xxClientError();
    }

    /**
     * HTTP 상태 코드가 {@code 5xx} 서버 오류 범주인지 판별합니다.
     *
     * @return {@code 5xx} 상태이면 {@code true}
     */
    public boolean is5xxServerError() {
        return httpStatus != null && httpStatus.is5xxServerError();
    }
}
