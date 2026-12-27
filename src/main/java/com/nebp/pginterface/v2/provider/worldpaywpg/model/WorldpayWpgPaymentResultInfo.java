package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 WPG {@code <orderStatus><payment>} 응답 요소의 승인·거절·상태 정보를 담는
 * 결과 모델 레코드입니다.
 *
 * @param paymentMethod 처리된 결제수단 코드(예: {@code "VISA_CREDIT-SSL"}, {@code "ECMC-SSL"})
 * @param amount 결제 통화 및 금액 정보
 * @param lastEvent 최근 거래 상태(예: {@code "AUTHORISED"}, {@code "CAPTURED"}, {@code "REFUSED"}, {@code "CANCELLED"}, {@code "SENT_FOR_REFUND"})
 * @param authorisationId 발급사 승인 번호({@code <AuthorisationId id="..."/>})
 * @param iso8583ReturnCode 거절·응답 시 ISO 8583 응답 코드({@code <ISO8583ReturnCode code="..."/>})
 * @param iso8583ReturnDescription ISO 8583 응답 설명({@code <ISO8583ReturnCode description="..."/>})
 * @param cvcResultDescription CVC 검증 결과 코드 설명({@code <CVCResultCode description="..."/>})
 * @param avsResultDescription AVS 검증 결과 코드 설명({@code <AVSResultCode description="..."/>})
 * @param maskedCardNumber 마스킹된 카드번호(예: {@code "4444********1111"})
 * @param riskScore WPG 위험 점수 문자열({@code <riskScore value="..."/>})
 * @param schemeTransactionIdentifier 후속 MIT 연결용 스킴 트랜잭션 식별자({@code <schemeResponse><transactionIdentifier>})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayWpgPaymentResultInfo(
        String paymentMethod,
        WorldpayWpgAmountInfo amount,
        String lastEvent,
        String authorisationId,
        String iso8583ReturnCode,
        String iso8583ReturnDescription,
        String cvcResultDescription,
        String avsResultDescription,
        String maskedCardNumber,
        String riskScore,
        String schemeTransactionIdentifier
) {
}
