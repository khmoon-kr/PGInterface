/**
 * 스트라이프(Stripe) 최신 GA API 버전({@code 2026-12-16.endive}) 기반의 PaymentIntents·환불 및
 * SetupIntents·고객·결제수단 연동을 담당하는 프로바이더 루트 패키지입니다.
 *
 * <p>이 패키지와 하위 패키지({@code config}, {@code client}, {@code request}, {@code response},
 * {@code model}, {@code exception})는 공통 코어({@code com.nebp.pginterface.v2.core})에만 의존하며,
 * 다른 PG 프로바이더 패키지를 참조하지 않고 비즈니스 로직 없이 공식 REST({@code application/x-www-form-urlencoded}
 * 요청 → {@code application/json} 응답) 규격과 1:1로 매핑합니다.
 */
package com.nebp.pginterface.v2.provider.stripe;
