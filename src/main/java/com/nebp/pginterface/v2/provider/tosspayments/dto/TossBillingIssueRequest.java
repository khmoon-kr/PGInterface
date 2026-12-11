package com.nebp.pginterface.v2.provider.tosspayments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TossBillingIssueRequest(
        String authKey,
        String customerKey
) {

    @Override
    public String toString() {
        return "TossBillingIssueRequest["
                + "authKey=[MASKED]"
                + ", customerKey=" + customerKey
                + ']';
    }
}
