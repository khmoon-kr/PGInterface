package com.ebp.pginterface.tosspayments.domain;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class InMemorySavedPaymentMethodRepository implements SavedPaymentMethodPort {

    private final ConcurrentHashMap<String, SavedPaymentMethod> store = new ConcurrentHashMap<>();

    @Override
    public SavedPaymentMethod save(SavedPaymentMethod method) {
        store.put(method.id(), method);
        return method;
    }

    @Override
    public Optional<SavedPaymentMethod> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public void updateStatus(String id, SavedPaymentMethodStatus status) {
        store.computeIfPresent(id, (key, existing) -> existing.withStatus(status));
    }
}
