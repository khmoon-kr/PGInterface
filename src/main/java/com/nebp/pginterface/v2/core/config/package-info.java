/**
 * PG 코어 계층의 기본 인프라 Bean을 구성하는 Spring 설정 패키지입니다.
 *
 * <p>모든 Bean은 레거시 충돌 방지를 위해 {@code v2*} 명시적 이름으로 등록되며,
 * {@code @ConditionalOnMissingBean}을 통해 호스트 애플리케이션의 KMS·JPA 구현체로
 * 손쉽게 대체할 수 있습니다.
 */
package com.nebp.pginterface.v2.core.config;
