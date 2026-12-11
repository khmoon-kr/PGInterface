package com.nebp.pginterface.v2.core.domain;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 별도 영속화 어댑터가 제공되지 않을 때 기본으로 사용되는 스레드 안전 인메모리
 * {@link SavedPaymentMethodPort} 저장소 구현체입니다.
 *
 * <p>운영 환경에서는 DB·JPA 기반 {@link SavedPaymentMethodPort} Bean을 등록해
 * 이 기본 구현체를 대체하는 것을 권장합니다.
 */
public class InMemorySavedPaymentMethodRepository implements SavedPaymentMethodPort {

    private final ConcurrentHashMap<String, SavedPaymentMethod> store = new ConcurrentHashMap<>();

    /**
     * 암호화된 빌링키가 담긴 저장 결제수단 정보를 메모리에 저장하거나 갱신합니다.
     *
     * @param method 저장할 {@link SavedPaymentMethod} 객체
     * @return 저장된 {@link SavedPaymentMethod} 객체
     */
    @Override
    public SavedPaymentMethod save(SavedPaymentMethod method) {
        store.put(method.id(), method);
        return method;
    }

    /**
     * 저장 결제수단 식별자로 저장된 결제수단 정보를 조회합니다.
     *
     * @param id 저장 결제수단 식별자
     * @return 조회된 결제수단 {@link Optional}
     */
    @Override
    public Optional<SavedPaymentMethod> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    /**
     * 지정한 저장 결제수단이 존재할 경우 활성/비활성 상태를 원자적으로 갱신합니다.
     *
     * @param id 상태를 변경할 저장 결제수단 식별자
     * @param status 변경할 {@link SavedPaymentMethodStatus} 상태
     */
    @Override
    public void updateStatus(String id, SavedPaymentMethodStatus status) {
        store.computeIfPresent(id, (key, existing) -> existing.withStatus(status));
    }
}
