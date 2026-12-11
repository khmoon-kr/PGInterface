package com.nebp.pginterface.v2.core.domain;

import java.util.Optional;

/**
 * 암호화된 고객 결제수단(빌링키) 정보를 저장·조회·상태 갱신하기 위한 영속화 포트 인터페이스입니다.
 *
 * <p>호스트 애플리케이션에서 JPA 등 영속 저장소 구현체를 Bean으로 등록하면
 * 기본 {@link InMemorySavedPaymentMethodRepository}가 자동으로 대체됩니다.
 */
public interface SavedPaymentMethodPort {

    /**
     * 암호화된 빌링키가 포함된 결제수단 정보를 저장하거나 갱신합니다.
     *
     * @param method 저장할 결제수단 도메인 객체
     * @return 영속화된 결제수단 객체
     */
    SavedPaymentMethod save(SavedPaymentMethod method);

    /**
     * 결제수단 식별자로 저장된 결제수단 정보를 조회합니다.
     *
     * @param id 저장 결제수단 식별자
     * @return 조회 결과 {@link Optional}
     */
    Optional<SavedPaymentMethod> findById(String id);

    /**
     * 저장된 결제수단의 활성/비활성 상태를 갱신합니다.
     *
     * @param id 상태를 변경할 결제수단 식별자
     * @param status 변경할 목표 상태
     */
    void updateStatus(String id, SavedPaymentMethodStatus status);
}
