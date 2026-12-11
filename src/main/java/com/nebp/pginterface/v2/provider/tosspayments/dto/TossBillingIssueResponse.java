package com.nebp.pginterface.v2.provider.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossBillingIssueResponse(
        String billingKey,
        String customerKey,
        String method,
        OffsetDateTime authenticatedAt,
        TossTransferInfo transfer,
        TossCardInfo card
) {

    @Override
    public String toString() {
        return "TossBillingIssueResponse["
                + "billingKey=[MASKED]"
                + ", customerKey=" + customerKey
                + ", method=" + method
                + ", authenticatedAt=" + authenticatedAt
                + ", transfer=" + transfer
                + ", card=" + card
                + ']';
    }
}
