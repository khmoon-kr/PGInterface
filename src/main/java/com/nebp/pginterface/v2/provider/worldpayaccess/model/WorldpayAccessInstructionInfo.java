package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스 결제 생성 요청({@code POST /api/payments})의 핵심 결제 지시 객체
 * ({@code instruction})를 표현하는 모델 레코드입니다.
 *
 * @param method 결제수단 방식(카드 결제 시 {@code "card"})
 * @param paymentInstrument 카드·세션·토큰 결제수단 상세 정보
 * @param narrative 카드 명세서 표기명 정보
 * @param value 결제 통화 및 최소 단위 금액
 * @param autoSettlement 승인 직후 자동 매입 활성화 설정(선택)
 * @param threeDS Integrated/External 3DS 인증 설정(선택)
 * @param tokenCreation 월드페이 토큰 동시 발급 설정(선택)
 * @param customerAgreement CIT 카드 저장 및 MIT 후속 과금 동의 정보(선택)
 * @param customer 3DS·위험도 평가용 고객 정보(선택)
 * @param fraud FraudSight 위험도 평가 설정(선택)
 * @param exemption SCA 면제 요청 설정(선택)
 * @param debtRepayment 채무 상환 거래 여부(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessInstructionInfo(
        String method,
        WorldpayAccessCardInstrument paymentInstrument,
        WorldpayAccessNarrativeInfo narrative,
        WorldpayAccessValueInfo value,
        WorldpayAccessAutoSettlementInfo autoSettlement,
        WorldpayAccessThreeDsOption threeDS,
        WorldpayAccessTokenCreationInfo tokenCreation,
        WorldpayAccessCustomerAgreementInfo customerAgreement,
        WorldpayAccessCustomerInfo customer,
        WorldpayAccessFraudOption fraud,
        WorldpayAccessExemptionOption exemption,
        Boolean debtRepayment
) {

    /**
     * 필수 카드 결제 항목(수단, 명세서 표기, 금액)과 3DS·자동매입 옵션으로 카드 결제 지시를 생성합니다.
     *
     * @param paymentInstrument 카드·세션·토큰 결제수단
     * @param narrative 명세서 표기 정보
     * @param value 결제 통화 및 금액
     * @param autoSettlement 자동 매입 설정(선택)
     * @param threeDS 3DS 설정(선택)
     * @return 생성된 카드 {@link WorldpayAccessInstructionInfo}
     */
    public static WorldpayAccessInstructionInfo card(
            WorldpayAccessCardInstrument paymentInstrument,
            WorldpayAccessNarrativeInfo narrative,
            WorldpayAccessValueInfo value,
            WorldpayAccessAutoSettlementInfo autoSettlement,
            WorldpayAccessThreeDsOption threeDS
    ) {
        return new WorldpayAccessInstructionInfo(
                "card", paymentInstrument, narrative, value, autoSettlement, threeDS,
                null, null, null, null, null, null
        );
    }
}
