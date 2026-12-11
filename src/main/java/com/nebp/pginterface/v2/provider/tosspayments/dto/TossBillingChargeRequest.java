package com.nebp.pginterface.v2.provider.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TossBillingChargeRequest(
        String customerKey,
        long amount,
        String orderId,
        String orderName,
        String customerEmail,
        String customerName
) {
}
