/**
 * 스트라이프(Stripe) API 연동 과정에서 발생하는 HTTP {@code 4xx}/{@code 5xx} 오류 응답 예외
 * ({@link com.nebp.pginterface.v2.provider.stripe.exception.StripeApiException}), 주요 에러 코드 열거형
 * ({@link com.nebp.pginterface.v2.provider.stripe.exception.StripeErrorCode}) 및 타임아웃·네트워크 전송 장애 예외
 * ({@link com.nebp.pginterface.v2.provider.stripe.exception.StripeTransportException})를 정의하는 패키지입니다.
 */
package com.nebp.pginterface.v2.provider.stripe.exception;
