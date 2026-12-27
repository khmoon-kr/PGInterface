package com.nebp.pginterface.v2.provider.omise.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.omise.model.OmiseCardInfo;
import com.nebp.pginterface.v2.provider.omise.model.OmisePlatformFeeInfo;
import com.nebp.pginterface.v2.provider.omise.model.OmiseRefundListInfo;
import com.nebp.pginterface.v2.provider.omise.model.OmiseTransactionFeesInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 오미세(Omise) 결제 생성({@code POST /charges}), 단건 조회({@code GET /charges/{id}}),
 * 수동 매입({@code POST /charges/{id}/capture}), 미매입 승인 역거래({@code POST /charges/{id}/reverse})
 * API가 반환하는 {@code Charge} 객체를 표현하는 불변 레코드입니다.
 *
 * @param object 리소스 객체 타입({@code "charge"})
 * @param id 결제 고유 식별자(예: {@code chrg_...})
 * @param livemode 운영 환경 거래 여부
 * @param location 결제 조회 API 경로
 * @param amount 최초 요청 결제 금액(통화 최소 단위 정수)
 * @param authorizedAmount 승인된 최대 금액
 * @param capturedAmount 실제 매입 완료된 누적 금액
 * @param refundedAmount 누적 환불 금액
 * @param net 수수료·부가세 차감 후 정산 순액
 * @param fee 오미세 결제 수수료
 * @param feeVat 수수료에 부과된 부가가치세
 * @param currency ISO 4217 3자리 결제 통화 코드
 * @param fundingAmount 계정 정산 통화 환산 금액
 * @param fundingCurrency 계정 정산 통화 코드
 * @param ip 거래 생성 시 기록된 고객 IP 주소
 * @param description 결제 설명
 * @param status 거래 상태({@code pending}, {@code successful}, {@code failed}, {@code expired}, {@code reversed})
 * @param authorized 카드 승인 완료 여부
 * @param capturable 현재 수동 매입 가능 상태 여부
 * @param capture 자동 매입 설정 여부
 * @param paid 매입(지급 확정) 완료 여부
 * @param reversible 현재 승인 취소(Reverse) 가능 여부
 * @param reversed 승인 취소(Reverse) 완료 여부
 * @param refundable 환불 가능 여부
 * @param voided 정산 전 환불로 인해 Void 처리되었는지 여부
 * @param expired 거래 만료 여부
 * @param canPerformVoid 즉시 Void 가능 여부
 * @param multiCapture 다중 부분 매입 지원 여부
 * @param authorizationType 승인 유형({@code pre_auth} 또는 {@code final_auth})
 * @param authenticatedBy 인증 수단(예: {@code 3DS}, {@code PASSKEY})
 * @param approvalCode 발급사 승인 번호
 * @param acquirerReferenceNumber 매입사 참조 번호
 * @param authorizeUri 3D Secure 등 고객 리다이렉트 인증 URL
 * @param returnUri 인증 완료 후 복귀할 가맹점 URL
 * @param failureCode 결제 실패 시 세부 사유 코드(예: {@code insufficient_fund}, {@code payment_rejected})
 * @param failureMessage 결제 실패 설명 메시지
 * @param merchantAdvice 거절 응답에 대한 가맹점 재시도 권고 문구
 * @param merchantAdviceCode 가맹점 재시도 권고 숫자 코드
 * @param refId 요청 시 전달한 멱등 참조 ID
 * @param customer 연관 고객 식별자(예: {@code cust_...})
 * @param card 과금된 마스킹 카드 상세 객체
 * @param refunds 거래에 연결된 환불 목록 객체
 * @param transaction 생성된 정산 트랜잭션 식별자(예: {@code trxn_...})
 * @param transactionFees 적용된 수수료율 정보
 * @param platformFee 플랫폼 수수료 정보
 * @param metadata 사용자 정의 메타데이터 맵
 * @param createdAt 거래 생성 일시(ISO-8601 UTC)
 * @param authorizedAt 승인 완료 일시(ISO-8601 UTC)
 * @param paidAt 매입 완료 일시(ISO-8601 UTC)
 * @param reversedAt 승인 역거래 완료 일시(ISO-8601 UTC)
 * @param expiresAt 만료 예정 일시(ISO-8601 UTC)
 * @param expiredAt 실제 만료 일시(ISO-8601 UTC)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OmiseChargeResponse(
        String object,
        String id,
        Boolean livemode,
        String location,
        Long amount,
        @JsonProperty("authorized_amount") Long authorizedAmount,
        @JsonProperty("captured_amount") Long capturedAmount,
        @JsonProperty("refunded_amount") Long refundedAmount,
        Long net,
        Long fee,
        @JsonProperty("fee_vat") Long feeVat,
        String currency,
        @JsonProperty("funding_amount") Long fundingAmount,
        @JsonProperty("funding_currency") String fundingCurrency,
        String ip,
        String description,
        String status,
        Boolean authorized,
        Boolean capturable,
        Boolean capture,
        Boolean paid,
        Boolean reversible,
        Boolean reversed,
        Boolean refundable,
        Boolean voided,
        Boolean expired,
        @JsonProperty("can_perform_void") Boolean canPerformVoid,
        @JsonProperty("multi_capture") Boolean multiCapture,
        @JsonProperty("authorization_type") String authorizationType,
        @JsonProperty("authenticated_by") String authenticatedBy,
        @JsonProperty("approval_code") String approvalCode,
        @JsonProperty("acquirer_reference_number") String acquirerReferenceNumber,
        @JsonProperty("authorize_uri") String authorizeUri,
        @JsonProperty("return_uri") String returnUri,
        @JsonProperty("failure_code") String failureCode,
        @JsonProperty("failure_message") String failureMessage,
        @JsonProperty("merchant_advice") String merchantAdvice,
        @JsonProperty("merchant_advice_code") String merchantAdviceCode,
        @JsonProperty("ref_id") String refId,
        String customer,
        OmiseCardInfo card,
        OmiseRefundListInfo refunds,
        String transaction,
        @JsonProperty("transaction_fees") OmiseTransactionFeesInfo transactionFees,
        @JsonProperty("platform_fee") OmisePlatformFeeInfo platformFee,
        Map<String, Object> metadata,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("authorized_at") String authorizedAt,
        @JsonProperty("paid_at") String paidAt,
        @JsonProperty("reversed_at") String reversedAt,
        @JsonProperty("expires_at") String expiresAt,
        @JsonProperty("expired_at") String expiredAt
) {

    /**
     * 메타데이터 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public OmiseChargeResponse {
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }
}
