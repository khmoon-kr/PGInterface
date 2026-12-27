package com.nebp.pginterface.v2.provider.omise.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import org.springframework.http.HttpStatusCode;

/**
 * 오미세(Omise) API 호출 중 HTTP {@code 4xx} 또는 {@code 5xx} 오류 응답을 수신했을 때
 * 발생하는 예외입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속해 HTTP 상태 코드, {@code code}({@code errorCode}),
 * 마스킹된 {@code message}({@code errorMessage})를 보존하며, 추가적으로 오미세 오류 문서 경로인
 * {@code location}({@link #getErrorLocation()})을 제공합니다.
 */
public class OmiseApiException extends ExternalApiException {

    private final String errorLocation;

    /**
     * HTTP 상태 코드와 오미세 에러 코드·메시지로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 오미세 {@code code}(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 메시지
     */
    public OmiseApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        this(httpStatus, errorCode, errorMessage, null);
    }

    /**
     * HTTP 상태 코드, 오미세 에러 코드·메시지 및 오류 안내 URL({@code location})을 담아 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 오미세 {@code code}(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 메시지
     * @param errorLocation 오미세 오류 문서 URL(없으면 {@code null})
     */
    public OmiseApiException(
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage,
            String errorLocation
    ) {
        super(
                "Omise API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
        this.errorLocation = errorLocation;
    }

    /**
     * 오미세 오류 응답 객체의 {@code location} 문서 URI를 반환합니다.
     *
     * @return 오류 문서 URI(미포함 시 {@code null})
     */
    public String getErrorLocation() {
        return errorLocation;
    }

    /**
     * 예외의 {@code errorCode}를 {@link OmiseErrorCode} 상수로 변환해 반환합니다.
     *
     * @return 매핑된 {@link OmiseErrorCode}(알 수 없는 코드면 {@link OmiseErrorCode#UNKNOWN})
     */
    public OmiseErrorCode resolveKnownErrorCode() {
        return OmiseErrorCode.fromCode(getErrorCode());
    }

    /**
     * 예외의 {@code errorCode}가 지정한 {@link OmiseErrorCode}와 일치하는지 비교합니다.
     *
     * @param expected 비교할 {@link OmiseErrorCode}
     * @return 일치하면 {@code true}
     */
    public boolean matches(OmiseErrorCode expected) {
        return expected != null && expected.code().equalsIgnoreCase(getErrorCode());
    }
}
