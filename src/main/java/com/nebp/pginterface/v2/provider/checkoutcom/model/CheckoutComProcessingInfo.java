package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 결제 요청·응답의 매입 처리 옵션 및 매입사 참조 정보({@code processing})를
 * 표현하는 불변 레코드입니다.
 *
 * @param retrievalReferenceNumber 매입사 RRN 참조 번호(응답)
 * @param acquirerTransactionId 매입사 거래 식별자(응답)
 * @param acquirerReferenceNumber 매입사 ARN 번호(매입·환불 액션 응답)
 * @param panPreference 네트워크 토큰·FPAN 우선순위 설정(예: {@code dpan}, {@code fpan})
 * @param provisionNetworkToken 네트워크 토큰 자동 프로비저닝 요청 여부
 * @param panTypeProcessed 실제 처리에 사용된 PAN 유형({@code dpan} 또는 {@code fpan})
 * @param ckoNetworkTokenAvailable 체크아웃닷컴 관리 네트워크 토큰 가용 여부
 * @param fallbackSourceUsed 폴백 카드 수단이 사용되었는지 여부
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComProcessingInfo(
        @JsonProperty("retrieval_reference_number") String retrievalReferenceNumber,
        @JsonProperty("acquirer_transaction_id") String acquirerTransactionId,
        @JsonProperty("acquirer_reference_number") String acquirerReferenceNumber,
        @JsonProperty("pan_preference") String panPreference,
        @JsonProperty("provision_network_token") Boolean provisionNetworkToken,
        @JsonProperty("pan_type_processed") String panTypeProcessed,
        @JsonProperty("cko_network_token_available") Boolean ckoNetworkTokenAvailable,
        @JsonProperty("fallback_source_used") Boolean fallbackSourceUsed
) {
}
