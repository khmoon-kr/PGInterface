package com.nebp.pginterface.v2.provider.worldpayaccess.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValidationErrorDetail;
import java.util.List;
import org.springframework.http.HttpStatusCode;

/**
 * 월드페이 엑세스(Worldpay Access) API 호출 중 HTTP 4xx 또는 5xx 오류 응답을 수신했을 때
 * 발생하는 예외입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속해 HTTP 상태 코드, {@code errorName}({@code errorCode}),
 * {@code message}({@code errorMessage})를 보존하며, 추가적으로 응답 헤더의 {@code WP-CorrelationId}와
 * 스키마 검증 상세 목록({@code validationErrors})을 불변 리스트로 제공합니다.
 */
public class WorldpayAccessApiException extends ExternalApiException {

    private final String correlationId;
    private final List<WorldpayAccessValidationErrorDetail> validationErrors;

    /**
     * HTTP 상태 코드와 월드페이 에러 식별자·메시지로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 월드페이 {@code errorName}(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 메시지
     */
    public WorldpayAccessApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        this(httpStatus, errorCode, errorMessage, null, List.of());
    }

    /**
     * HTTP 상태 코드, 에러 식별자·메시지, 상관관계 ID({@code WP-CorrelationId}) 및
     * 필드별 검증 오류 목록을 담아 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode 월드페이 {@code errorName}(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 메시지
     * @param correlationId 응답 헤더의 {@code WP-CorrelationId}(없으면 {@code null})
     * @param validationErrors 스키마 검증 오류 상세 목록(없으면 빈 리스트)
     */
    public WorldpayAccessApiException(
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage,
            String correlationId,
            List<WorldpayAccessValidationErrorDetail> validationErrors
    ) {
        super(
                "WorldpayAccess API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
        this.correlationId = correlationId;
        this.validationErrors = (validationErrors != null) ? List.copyOf(validationErrors) : List.of();
    }

    /**
     * 월드페이 응답 헤더에 포함된 {@code WP-CorrelationId} 추적 식별자를 반환합니다.
     *
     * @return 상관관계 식별자(미포함 시 {@code null})
     */
    public String getCorrelationId() {
        return correlationId;
    }

    /**
     * 스키마 검증 실패 시 함께 반환된 필드별 검증 오류 상세 불변 목록을 반환합니다.
     *
     * @return 검증 오류 상세 목록(없으면 빈 리스트)
     */
    public List<WorldpayAccessValidationErrorDetail> getValidationErrors() {
        return validationErrors;
    }

    /**
     * 예외의 {@code errorCode}가 지정한 {@link WorldpayAccessErrorCode}와 일치하는지 비교합니다.
     *
     * @param code 비교할 {@link WorldpayAccessErrorCode}
     * @return 일치하면 {@code true}
     */
    public boolean matches(WorldpayAccessErrorCode code) {
        return code != null && code.code().equals(getErrorCode());
    }
}
