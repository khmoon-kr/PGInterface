package com.nebp.pginterface.v2.provider.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossCancelDetail(
        String transactionKey,
        String cancelReason,
        Long cancelAmount,
        OffsetDateTime canceledAt,
        Long refundableAmount,
        String cancelStatus
) {
}
