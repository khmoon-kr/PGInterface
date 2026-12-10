package com.ebp.pginterface.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossTransferInfo(
        String bankCode,
        String settlementStatus
) {
}
