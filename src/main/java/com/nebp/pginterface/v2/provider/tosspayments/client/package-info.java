/**
 * 격리된 기반 {@code RestClient}와 {@code RestClientFactory}를 사용해 일반결제·취소·조회
 * ({@code TossPaymentsPaymentClient})와 빌링키 발급·자동결제·삭제({@code TossPaymentsBillingClient})
 * API를 각각 1:1로 호출하고, 요청별 {@code BasicAuth} 동적 적용, {@code PathSegmentValidator} 경로 검증,
 * {@code Idempotency-Key} 헤더 부여, 오류 응답 역직렬화 및 전송 장애 예외 마스킹을 담당하는 클라이언트 패키지입니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.client;
