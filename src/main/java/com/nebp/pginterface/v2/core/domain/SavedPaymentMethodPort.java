package com.nebp.pginterface.v2.core.domain;

import java.util.Optional;

public interface SavedPaymentMethodPort {

    SavedPaymentMethod save(SavedPaymentMethod method);

    Optional<SavedPaymentMethod> findById(String id);

    void updateStatus(String id, SavedPaymentMethodStatus status);
}
