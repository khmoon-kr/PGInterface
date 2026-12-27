package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 카드 저장 동의(CIT Card-on-File) 및 정기·비정기 가맹점 주도 거래(MIT) 조건을 정의하는
 * {@code instruction.customerAgreement} 모델 레코드입니다.
 *
 * @param type 동의 유형({@code "cardOnFile"}, {@code "subscription"}, {@code "installment"}, {@code "unscheduled"})
 * @param storedCardUsage 저장 카드 사용 단계({@code "first"} 최초 등록 또는 {@code "subsequent"} 후속 과금)
 * @param schemeReference 최초 CIT 승인 시 발급되어 후속 MIT 연결에 사용하는 카드사 스킴 참조 번호(선택)
 * @param schemeSupplementaryReference Mastercard TLID 보조 스킴 참조 번호(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessCustomerAgreementInfo(
        String type,
        String storedCardUsage,
        String schemeReference,
        String schemeSupplementaryReference
) {

    /**
     * 최초 카드 저장(CIT {@code cardOnFile} + {@code first}) 동의 정보를 생성합니다.
     *
     * @return 최초 카드 저장용 {@link WorldpayAccessCustomerAgreementInfo}
     */
    public static WorldpayAccessCustomerAgreementInfo firstCardOnFile() {
        return new WorldpayAccessCustomerAgreementInfo("cardOnFile", "first", null, null);
    }

    /**
     * 최초 정기 구독 등록(CIT {@code subscription} + {@code first}) 동의 정보를 생성합니다.
     *
     * @return 최초 정기 구독용 {@link WorldpayAccessCustomerAgreementInfo}
     */
    public static WorldpayAccessCustomerAgreementInfo firstSubscription() {
        return new WorldpayAccessCustomerAgreementInfo("subscription", "first", null, null);
    }

    /**
     * 후속 정기 구독 과금(MIT {@code subscription} + {@code subsequent}) 동의 정보를 생성합니다.
     *
     * @param schemeReference 최초 승인 응답에서 수신한 {@code schemeReference}
     * @return 후속 정기 구독 과금용 {@link WorldpayAccessCustomerAgreementInfo}
     */
    public static WorldpayAccessCustomerAgreementInfo subsequentSubscription(String schemeReference) {
        return new WorldpayAccessCustomerAgreementInfo("subscription", "subsequent", schemeReference, null);
    }
}
