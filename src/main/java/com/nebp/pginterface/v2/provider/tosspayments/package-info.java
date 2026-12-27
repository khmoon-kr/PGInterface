/**
 * 토스페이먼츠(TossPayments) 백엔드 REST API를 1:1로 호출하는 공급사 루트 패키지입니다.
 *
 * <p>토스페이먼츠 전용 마스킹 정책({@code TossPaymentsMasking}), 격리 구성된 전용 Spring
 * {@code RestClient} 및 역할별로 분리된 {@code TossPaymentsPaymentClient}·
 * {@code TossPaymentsBillingClient}를 사용해 API 요청({@code request})·응답({@code response})·
 * 하위 모델({@code model}) 직렬화, 마스킹 로깅 및 예외 변환을 담당합니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments;
