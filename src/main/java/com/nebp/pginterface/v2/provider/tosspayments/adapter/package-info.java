/**
 * {@link com.nebp.pginterface.v2.core.domain.PgCredentials}와 결제 요청 인자를 직접 전달받아
 * 토스페이먼츠 일반결제 승인({@code confirm}), 빌링 수단 등록({@code registerMethod}),
 * 수단 등록 및 초회결제({@code registerMethodAndCharge}), 기저장 수단 결제({@code chargeSavedMethod}),
 * 결제 취소({@code cancel}), 주문 대사({@code reconcileByOrderId})를 오케스트레이션하는
 * 어댑터 패키지입니다.
 *
 * <p>단일 책임 원칙(SRP)에 따라 {@code TossPaymentsAdapter}(상위 플로우 조율),
 * {@code TossPaymentsValidator}(입력·수단·금액 검증), {@code TossPaymentsBillingKeyManager}(빌링키 암복호화·저장 관리),
 * {@code TossPaymentsResponseMapper}(사후 금액 검증 및 결과 매핑),
 * {@code TossPaymentsErrorTranslator}(오류 번역 및 수단 비활성화)로 책임을 분리했습니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.adapter;
