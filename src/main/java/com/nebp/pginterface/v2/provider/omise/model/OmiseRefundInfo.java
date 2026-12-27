package com.nebp.pginterface.v2.provider.omise.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 오미세(Omise) 결제({@code Charge.refunds.data[]}) 내부에 포함되는 환불 단건 요약 정보를
 * 표현하는 불변 레코드입니다.
 *
 * @param object 리소스 객체 타입({@code "refund"})
 * @param id 환불 고유 식별자(예: {@code rfnd_...})
 * @param location 환불 조회 API 경로
 * @param amount 환불 금액(통화 최소 단위 정수)
 * @param currency ISO 4217 3자리 통화 코드
 * @param fundingAmount 정산 통화 기준 환불 금액
 * @param fundingCurrency 계정 정산 통화 코드
 * @param voided 매입 정산 전 승인 취소(Void)로 대체 처리되었는지 여부
 * @param charge 원거래 Charge 식별자(예: {@code chrg_...})
 * @param transaction 연관 정산 트랜잭션 식별자(예: {@code trxn_...})
 * @param status 환불 처리 상태
 * @param reason 환불 사유 문자열(선택)
 * @param refId 환불 멱등 참조 ID(선택)
 * @param approvalCode 발급사 승인 번호(선택)
 * @param acquirerReferenceNumber 매입사 ARN 참조 번호(선택)
 * @param metadata 사용자 정의 메타데이터 맵(선택)
 * @param createdAt 환불 생성 일시(ISO-8601 UTC 문자열)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OmiseRefundInfo(
        String object,
        String id,
        String location,
        Long amount,
        String currency,
        @JsonProperty("funding_amount") Long fundingAmount,
        @JsonProperty("funding_currency") String fundingCurrency,
        Boolean voided,
        String charge,
        String transaction,
        String status,
        String reason,
        @JsonProperty("ref_id") String refId,
        @JsonProperty("approval_code") String approvalCode,
        @JsonProperty("acquirer_reference_number") String acquirerReferenceNumber,
        Map<String, Object> metadata,
        @JsonProperty("created_at") String createdAt
) {

    /**
     * 메타데이터 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public OmiseRefundInfo {
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }
}
