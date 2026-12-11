package com.nebp.pginterface.v2.provider.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossCardInfo(
        String issuerCode,
        String acquirerCode,
        String number,
        Integer installmentPlanMonths,
        String approveNo,
        String cardType,
        String ownerType,
        Long amount
) {
}
