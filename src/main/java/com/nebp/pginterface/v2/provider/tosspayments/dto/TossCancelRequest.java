package com.nebp.pginterface.v2.provider.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TossCancelRequest(
        String cancelReason,
        Long cancelAmount
) {

    public static TossCancelRequest fullCancel(String cancelReason) {
        return new TossCancelRequest(cancelReason, null);
    }

    public static TossCancelRequest partialCancel(String cancelReason, long cancelAmount) {
        return new TossCancelRequest(cancelReason, cancelAmount);
    }
}
