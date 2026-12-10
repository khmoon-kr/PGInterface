package com.ebp.pginterface.tosspayments.domain;

import java.time.OffsetDateTime;

public record SavedPaymentMethod(
        String id,
        String customerKey,
        EbpPaymentMethodType methodType,
        String encryptedBillingKey,
        String bankCode,
        SavedPaymentMethodStatus status,
        OffsetDateTime authenticatedAt
) {

    public SavedPaymentMethod withStatus(SavedPaymentMethodStatus newStatus) {
        return new SavedPaymentMethod(
                id,
                customerKey,
                methodType,
                encryptedBillingKey,
                bankCode,
                newStatus,
                authenticatedAt
        );
    }

    @Override
    public String toString() {
        return "SavedPaymentMethod["
                + "id=" + id
                + ", customerKey=" + customerKey
                + ", methodType=" + methodType
                + ", encryptedBillingKey=[MASKED]"
                + ", bankCode=" + bankCode
                + ", status=" + status
                + ", authenticatedAt=" + authenticatedAt
                + ']';
    }
}
