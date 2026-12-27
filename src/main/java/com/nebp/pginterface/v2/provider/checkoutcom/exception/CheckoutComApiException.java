package com.nebp.pginterface.v2.provider.checkoutcom.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import java.util.List;
import org.springframework.http.HttpStatusCode;

/**
 * 체크아웃닷컴(Checkout.com) API 호출 중 HTTP {@code 4xx} 또는 {@code 5xx} 오류 응답을 수신했을 때
 * 발생하는 예외입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속해 HTTP 상태 코드, {@code error_type}({@code errorCode}),
 * 요약 오류 메시지({@code errorMessage})를 보존하며, 추가적으로 {@code request_id}(또는 응답 헤더의
 * {@code Cko-Request-Id})와 세부 오류 코드 목록({@code error_codes})을 불변 리스트로 제공합니다.
 */
public class CheckoutComApiException extends ExternalApiException {

    private final String requestId;
    private final List<String> errorCodes;

    /**
     * HTTP 상태 코드와 체크아웃닷컴 에러 유형·메시지로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 체크아웃닷컴 {@code error_type}(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 요약 오류 메시지
     */
    public CheckoutComApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        this(httpStatus, errorCode, errorMessage, null, List.of());
    }

    /**
     * HTTP 상태 코드, 에러 유형·메시지, 요청 추적 ID({@code request_id} / {@code Cko-Request-Id}) 및
     * 세부 {@code error_codes} 배열을 담아 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 체크아웃닷컴 {@code error_type}(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 요약 오류 메시지
     * @param requestId 체크아웃닷컴 요청 추적 식별자(없으면 {@code null})
     * @param errorCodes 세부 검증·거절 오류 코드 목록(없으면 빈 리스트)
     */
    public CheckoutComApiException(
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage,
            String requestId,
            List<String> errorCodes
    ) {
        super(
                "CheckoutCom API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
        this.requestId = requestId;
        this.errorCodes = (errorCodes != null) ? List.copyOf(errorCodes) : List.of();
    }

    /**
     * 체크아웃닷컴 오류 본문의 {@code request_id} 또는 응답 헤더의 {@code Cko-Request-Id}를 반환합니다.
     *
     * @return 요청 추적 식별자(미포함 시 {@code null})
     */
    public String getRequestId() {
        return requestId;
    }

    /**
     * 체크아웃닷컴 오류 본문의 세부 {@code error_codes} 불변 목록을 반환합니다.
     *
     * @return 세부 오류 코드 목록(없으면 빈 리스트)
     */
    public List<String> getErrorCodes() {
        return errorCodes;
    }

    /**
     * 상위 {@code errorCode}({@code error_type}) 또는 첫 번째 세부 {@code errorCodes} 항목을
     * {@link CheckoutComErrorCode} 상수로 매핑해 반환합니다.
     *
     * @return 매핑된 {@link CheckoutComErrorCode}(알 수 없는 코드면 {@link CheckoutComErrorCode#UNKNOWN})
     */
    public CheckoutComErrorCode resolveKnownErrorCode() {
        CheckoutComErrorCode primary = CheckoutComErrorCode.fromCode(getErrorCode());
        if (primary != CheckoutComErrorCode.UNKNOWN) {
            return primary;
        }
        for (String detail : errorCodes) {
            CheckoutComErrorCode resolved = CheckoutComErrorCode.fromCode(detail);
            if (resolved != CheckoutComErrorCode.UNKNOWN) {
                return resolved;
            }
        }
        return CheckoutComErrorCode.UNKNOWN;
    }

    /**
     * 예외의 상위 {@code errorCode}({@code error_type}) 또는 {@code errorCodes} 목록 중 하나가
     * 지정한 {@link CheckoutComErrorCode}와 일치하는지 판별합니다.
     *
     * @param expected 비교할 {@link CheckoutComErrorCode}
     * @return 일치하는 항목이 있으면 {@code true}
     */
    public boolean matches(CheckoutComErrorCode expected) {
        if (expected == null) {
            return false;
        }
        if (expected.code().equalsIgnoreCase(getErrorCode())) {
            return true;
        }
        for (String detail : errorCodes) {
            if (expected.code().equalsIgnoreCase(detail)) {
                return true;
            }
        }
        return false;
    }
}
