/**
 * 스트라이프(Stripe) 요청·응답 DTO에서 공통으로 참조하거나 내부에 중첩되는 하위 도메인 모델
 * (자동 결제수단 옵션, 카드 3DS 옵션, {@code next_action} 리다이렉트 정보, 카드·청구지 상세,
 * 고객 인보이스 기본 수단 설정, 중첩 에러 상세 등)을 불변 {@code record}로 정의하는 패키지입니다.
 */
package com.nebp.pginterface.v2.provider.stripe.model;
