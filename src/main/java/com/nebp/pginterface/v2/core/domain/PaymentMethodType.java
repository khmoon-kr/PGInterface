package com.nebp.pginterface.v2.core.domain;

/**
 * 개별 PG 공급사가 지원하는 결제수단 유형을 코어 도메인에서 PG 독립적으로 다루기 위한 인터페이스입니다.
 *
 * <p>각 PG 공급사 모듈({@code v2.provider.<pg>})은 자체 결제수단 열거형에서 이 인터페이스를 구현합니다.
 */
public interface PaymentMethodType {

    /**
     * 결제수단을 식별하는 표준 코드 문자열을 반환합니다.
     *
     * @return 결제수단 식별 코드
     */
    String code();
}
