package com.ebp.pginterface.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossEasyPayInfo(
        String provider,
        Long amount,
        Long discountAmount
) {
}
