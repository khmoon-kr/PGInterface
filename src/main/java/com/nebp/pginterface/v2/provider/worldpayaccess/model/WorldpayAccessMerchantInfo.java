package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스(Worldpay Access) 결제 요청의 가맹점 엔티티 및 업종 분류(MCC) 정보를 담는
 * 모델 레코드입니다.
 *
 * @param entity 월드페이로부터 발급받은 가맹점 라우팅 엔티티 식별자(필수, 예: {@code "default"})
 * @param mcc 선택적 업종 코드(Merchant Category Code, 4자리 숫자 문자열)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessMerchantInfo(
        String entity,
        String mcc
) {

    /**
     * 필수 가맹점 엔티티 식별자만으로 {@link WorldpayAccessMerchantInfo}를 생성합니다.
     *
     * @param entity 월드페이 가맹점 엔티티 식별자
     * @return 생성된 {@link WorldpayAccessMerchantInfo}
     */
    public static WorldpayAccessMerchantInfo of(String entity) {
        return new WorldpayAccessMerchantInfo(entity, null);
    }
}
