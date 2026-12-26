package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 계좌이체 및 빠른계좌이체 응답 내 은행 상세 정보를 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param bankCode 계좌 은행 코드
 * @param settlementStatus 정산 상태
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsTransferInfo(
        String bankCode,
        String settlementStatus
) {
}
