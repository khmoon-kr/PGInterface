/**
 * 네이버페이(Naver Pay) 온라인 단건결제(v2 / v2.2 / v2.3) 및 자동·정기결제(Recurrent v1 / v3) API를
 * 1:1로 호출하기 위한 프로바이더 루트 패키지입니다.
 *
 * <p>본 패키지와 하위 패키지({@code config}, {@code client}, {@code request}, {@code response},
 * {@code model}, {@code exception})는 코어 계층({@code com.nebp.pginterface.v2.core.*})에만 단방향 의존하며,
 * 다른 PG 프로바이더 패키지를 참조하지 않고 비즈니스 로직 없이 순수 API 통신·마스킹·예외 변환만 수행합니다.
 */
package com.nebp.pginterface.v2.provider.naverpay;
