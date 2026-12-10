package com.ebp.pginterface.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossConfirmRequest(
        String paymentKey,
        String orderId,
        long amount
) {
}
