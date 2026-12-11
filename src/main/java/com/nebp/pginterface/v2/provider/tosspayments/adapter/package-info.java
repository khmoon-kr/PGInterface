/**
 * 코어 {@link com.nebp.pginterface.v2.core.domain.PgCredentials} 및
 * {@link com.nebp.pginterface.v2.core.domain.PaymentIntentCommand}를 받아 토스페이먼츠
 * 일반결제 승인, 결제수단(빌링키) 등록 및 즉시결제, 저장 결제수단 결제, 취소, 주문 대사를
 * 오케스트레이션하는 어댑터 패키지입니다.
 *
 * <p>단일 책임 원칙(SRP)에 따라 {@code TossPaymentsAdapter}(상위 플로우 조율),
 * {@code TossPaymentsValidator}(입력·수단·금액 검증), {@code TossPaymentsBillingKeyManager}(빌링키 암복호화·저장 관리),
 * {@code TossPaymentsResponseMapper}(사후 금액 검증 및 결과 매핑),
 * {@code TossPaymentsErrorTranslator}(오류 번역 및 수단 비활성화)로 책임을 분리했습니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.adapter;
