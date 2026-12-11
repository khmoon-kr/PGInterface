package com.nebp.pginterface.v2.provider.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentResponse(
        String paymentKey,
        String orderId,
        String orderName,
        String status,
        String method,
        Long totalAmount,
        Long balanceAmount,
        OffsetDateTime requestedAt,
        OffsetDateTime approvedAt,
        TossEasyPayInfo easyPay,
        TossTransferInfo transfer,
        TossCardInfo card,
        List<TossCancelDetail> cancels
) {

    public TossPaymentResponse {
        if (cancels != null) {
            cancels = List.copyOf(cancels);
        }
    }
}
