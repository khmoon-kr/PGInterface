package com.nebp.pginterface.v2.provider.tosspayments.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 빌링키 삭제 API({@code DELETE /v1/billing/{billingKey}}) 응답 본문을
 * 역직렬화하는 불변 DTO 레코드입니다.
 *
 * <p>{@link #toString()} 호출 시 평문 {@code billingKey}는 {@code [MASKED]} 처리됩니다.
 *
 * @param billingKey 삭제 완료된 빌링키
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsBillingDeleteResponse(
        String billingKey
) {

    /**
     * 로그 출력 시 {@code billingKey} 민감정보를 {@code [MASKED]}로 치환한 문자열 표현을 반환합니다.
     *
     * @return 빌링키가 마스킹된 응답 DTO 문자열
     */
    @Override
    public String toString() {
        return "TossPaymentsBillingDeleteResponse[billingKey=[MASKED]]";
    }
}
