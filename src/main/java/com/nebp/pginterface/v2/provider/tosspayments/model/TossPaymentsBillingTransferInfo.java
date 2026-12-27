package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 빌링키 발급 응답({@code Billing} 객체)의 자동결제 계좌 목록({@code transfers})
 * 개별 항목을 역직렬화하는 불변 DTO 레코드입니다.
 *
 * <p>{@link #toString()} 출력 시 계좌번호({@code bankAccountNumber})는 {@code [MASKED]} 처리됩니다.
 *
 * @param bankName 계좌 은행명
 * @param bankCode 은행 두 자리 코드
 * @param bankAccountNumber 마스킹된 계좌번호
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsBillingTransferInfo(
        String bankName,
        String bankCode,
        String bankAccountNumber
) {

    /**
     * 로그 출력 시 {@code bankAccountNumber} 필드를 {@code [MASKED]}로 치환한 문자열 표현을 반환합니다.
     *
     * @return 계좌번호가 마스킹된 계좌 정보 문자열
     */
    @Override
    public String toString() {
        return "TossPaymentsBillingTransferInfo["
                + "bankName=" + bankName
                + ", bankCode=" + bankCode
                + ", bankAccountNumber=[MASKED]"
                + ']';
    }
}
