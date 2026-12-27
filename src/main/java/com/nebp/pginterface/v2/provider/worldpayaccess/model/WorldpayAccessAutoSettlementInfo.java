package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 승인 직후 자동 매입(Auto Settlement) 활성화 여부를 설정하는 월드페이 엑세스 하위 모델 레코드입니다.
 *
 * @param enabled 자동 매입 활성화 여부({@code true} 설정 시 승인 직후 {@code sentForSettlement}로 전환)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessAutoSettlementInfo(
        Boolean enabled
) {

    /**
     * 자동 매입이 활성화된({@code enabled = true}) 설정 객체를 반환합니다.
     *
     * @return 자동 매입 활성화 {@link WorldpayAccessAutoSettlementInfo}
     */
    public static WorldpayAccessAutoSettlementInfo enable() {
        return new WorldpayAccessAutoSettlementInfo(Boolean.TRUE);
    }

    /**
     * 수동 매입(승인 후 별도 {@code settlePayment} 호출)을 위한 비활성화({@code enabled = false}) 설정을 반환합니다.
     *
     * @return 자동 매입 비활성화 {@link WorldpayAccessAutoSettlementInfo}
     */
    public static WorldpayAccessAutoSettlementInfo disable() {
        return new WorldpayAccessAutoSettlementInfo(Boolean.FALSE);
    }
}
