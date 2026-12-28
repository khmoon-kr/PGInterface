package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalErrorDetail;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import java.util.List;

/**
 * 페이팔 REST v2/v3 표준 오류 본문({@code name}, {@code message}, {@code debug_id}, {@code details[]})과
 * OAuth 2.0 오류 본문({@code error}, {@code error_description})을 통합 역직렬화하는 불변 레코드입니다.
 *
 * @param name 페이팔 상위 오류 분류명(예: {@code UNPROCESSABLE_ENTITY}, {@code RESOURCE_NOT_FOUND})
 * @param message 상위 오류 요약 메시지
 * @param debugId 페이팔 내부 추적용 {@code debug_id}
 * @param details 세부 이슈·필드 오류 목록({@code details[]})
 * @param links 오류 관련 문서 HATEOAS 링크 목록
 * @param error OAuth2 오류 코드(예: {@code invalid_client})
 * @param errorDescription OAuth2 오류 상세 설명
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalErrorResponse(
        String name,
        String message,
        @JsonProperty("debug_id") String debugId,
        List<PayPalErrorDetail> details,
        List<PayPalLinkInfo> links,
        String error,
        @JsonProperty("error_description") String errorDescription
) {

    /**
     * 세부 이슈 목록과 링크 목록을 각각 불변 리스트로 방어적 복사합니다.
     */
    public PayPalErrorResponse {
        details = (details != null) ? List.copyOf(details) : List.of();
        links = (links != null) ? List.copyOf(links) : List.of();
    }
}
