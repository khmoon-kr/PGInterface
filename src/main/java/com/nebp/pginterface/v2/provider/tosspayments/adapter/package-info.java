/**
 * 코어 {@link com.nebp.pginterface.v2.core.domain.PgCredentials} 및
 * {@link com.nebp.pginterface.v2.core.domain.PaymentIntentCommand}를 받아 토스페이먼츠
 * 일반결제 승인, 결제수단(빌링키) 등록 및 즉시결제, 저장 결제수단 결제, 취소, 주문 대사를
 * 오케스트레이션하는 어댑터 패키지입니다.
 *
 * <p>스토어별 동적 인증 키 전달, 원장 금액 사전/사후 검증, {@code ALREADY_PROCESSED_PAYMENT}
 * 멱등 조회 복구, 타임아웃·{@code 5xx} 발생 시 {@code UNKNOWN}({@code PENDING_RECONCILE})
 * 안전 반환 및 빌링키 암호화 저장을 수행합니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.adapter;
