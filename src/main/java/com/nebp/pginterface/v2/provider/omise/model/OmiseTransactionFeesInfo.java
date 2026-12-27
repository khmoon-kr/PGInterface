package com.nebp.pginterface.v2.provider.omise.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 오미세(Omise) 결제 응답의 거래 수수료율 상세({@code transaction_fees})를 표현하는 불변 레코드입니다.
 *
 * @param feeFlat 건당 정액 수수료 문자열
 * @param feeRate 정률 수수료율 문자열(예: {@code "3.65"})
 * @param vatRate 부가가치세율 문자열(예: {@code "7.0"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OmiseTransactionFeesInfo(
        @JsonProperty("fee_flat") String feeFlat,
        @JsonProperty("fee_rate") String feeRate,
        @JsonProperty("vat_rate") String vatRate
) {
}
