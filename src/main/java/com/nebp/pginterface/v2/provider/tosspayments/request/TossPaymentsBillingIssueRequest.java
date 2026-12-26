package com.nebp.pginterface.v2.provider.tosspayments.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 빌링키 발급 API({@code POST /v1/billing/authorizations/issue}) 요청 본문을
 * 표현하는 불변 DTO 레코드입니다.
 *
 * <p>{@link #toString()} 출력 시 1회성 인증 키 {@code authKey}는 {@code [MASKED]} 처리됩니다.
 *
 * @param authKey 결제창 인증 완료 후 발급된 1회성 인증 키
 * @param customerKey 가맹점 고객 식별자
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsBillingIssueRequest(
        String authKey,
        String customerKey
) {

    /**
     * 로그 출력 시 {@code authKey} 민감정보를 {@code [MASKED]}로 치환한 문자열 표현을 반환합니다.
     *
     * @return 민감 키가 마스킹된 요청 DTO 문자열
     */
    @Override
    public String toString() {
        return "TossPaymentsBillingIssueRequest["
                + "authKey=[MASKED]"
                + ", customerKey=" + customerKey
                + ']';
    }
}
