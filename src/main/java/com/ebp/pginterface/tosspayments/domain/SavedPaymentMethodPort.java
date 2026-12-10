package com.ebp.pginterface.tosspayments.domain;

import java.util.Optional;

public interface SavedPaymentMethodPort {

    SavedPaymentMethod save(SavedPaymentMethod method);

    Optional<SavedPaymentMethod> findById(String id);

    void updateStatus(String id, SavedPaymentMethodStatus status);
}
