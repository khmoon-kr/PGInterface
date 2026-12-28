package com.nebp.pginterface.v2.provider.paypal.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalErrorDetail;
import java.util.List;
import org.springframework.http.HttpStatusCode;

/**
 * 페이팔(PayPal) OAuth2, Orders v2, Payments v2 및 Vault v3 API 호출 중
 * HTTP {@code 4xx}/{@code 5xx} 오류 응답을 수신했을 때 발생하는 예외 클래스입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속하며, 페이팔 추적 식별자({@code debug_id}),
 * 상위 오류 분류명({@code name}, 예: {@code UNPROCESSABLE_ENTITY}), 세부 이슈 목록({@code details[]})을
 * 함께 보존합니다. {@code details[0].issue}가 존재할 경우 {@link #getErrorCode()}는 세부 이슈 코드를
 * 우선 반환하여 상위 애플리케이션이 실제 거절 사유로 즉시 분기할 수 있도록 합니다.
 */
public class PayPalApiException extends ExternalApiException {

    private final String errorName;
    private final String debugId;
    private final List<PayPalErrorDetail> details;

    /**
     * HTTP 상태 코드와 기본 오류 코드·메시지만으로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 페이팔 이슈 코드 또는 오류명
     * @param errorMessage 마스킹된 상세 오류 메시지
     */
    public PayPalApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        this(httpStatus, errorCode, errorMessage, errorCode, null, List.of());
    }

    /**
     * HTTP 상태 코드, 대표 이슈 코드, 오류 메시지, 상위 {@code name}, {@code debug_id} 및 세부 이슈 목록으로
     * 페이팔 API 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 대표 이슈 코드({@code details[0].issue}) 또는 상위 {@code name}/{@code error}
     * @param errorMessage 마스킹된 상세 오류 메시지
     * @param errorName 페이팔 상위 오류 분류명({@code name} 또는 OAuth {@code error})
     * @param debugId 페이팔 기술지원 추적용 {@code debug_id}(미포함 시 {@code null})
     * @param details 세부 필드·이슈 목록({@code null}이면 빈 불변 리스트)
     */
    public PayPalApiException(
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage,
            String errorName,
            String debugId,
            List<PayPalErrorDetail> details
    ) {
        super(
                "PayPal API error [" + httpStatus.value() + "] " + errorCode
                        + (debugId != null ? " (debug_id=" + debugId + ")" : "") + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
        this.errorName = errorName;
        this.debugId = debugId;
        this.details = (details != null) ? List.copyOf(details) : List.of();
    }

    /**
     * 페이팔 오류 본문의 상위 오류 분류명({@code name}, 예: {@code UNPROCESSABLE_ENTITY})을 반환합니다.
     *
     * @return 상위 오류 분류명(없으면 {@code null})
     */
    public String getErrorName() {
        return errorName;
    }

    /**
     * 페이팔 기술지원 및 로그 상관관계 추적용 {@code debug_id}를 반환합니다.
     *
     * @return 페이팔 {@code debug_id}(미포함 시 {@code null})
     */
    public String getDebugId() {
        return debugId;
    }

    /**
     * 페이팔 오류 본문의 세부 이슈 목록({@code details[]})을 불변 리스트로 반환합니다.
     *
     * @return 불변 {@link PayPalErrorDetail} 목록
     */
    public List<PayPalErrorDetail> getDetails() {
        return details;
    }

    /**
     * 대표 {@code errorCode}를 {@link PayPalErrorCode} 열거형 상수로 변환합니다.
     *
     * @return 매핑된 {@link PayPalErrorCode}(알 수 없는 코드면 {@link PayPalErrorCode#UNKNOWN})
     */
    public PayPalErrorCode resolveKnownErrorCode() {
        return PayPalErrorCode.fromCode(getErrorCode());
    }

    /**
     * 대표 {@code errorCode}, 상위 {@code errorName} 또는 {@code details[].issue} 중 하나라도
     * 지정한 {@link PayPalErrorCode}와 일치하는지 확인합니다.
     *
     * @param expected 비교할 {@link PayPalErrorCode}
     * @return 대소문자 무관하게 일치 항목이 있으면 {@code true}
     */
    public boolean matches(PayPalErrorCode expected) {
        if (expected == null) {
            return false;
        }
        String target = expected.code();
        if (target.equalsIgnoreCase(getErrorCode()) || target.equalsIgnoreCase(errorName)) {
            return true;
        }
        return details.stream().anyMatch(d -> d.issue() != null && target.equalsIgnoreCase(d.issue()));
    }
}
