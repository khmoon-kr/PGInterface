/**
 * 스트라이프(Stripe) PaymentIntents·환불 API를 1:1로 호출하는
 * {@link com.nebp.pginterface.v2.provider.stripe.client.StripePaymentIntentClient},
 * SetupIntents·고객·결제수단 관리 API를 1:1로 호출하는
 * {@link com.nebp.pginterface.v2.provider.stripe.client.StripePaymentMethodClient} 및
 * 불변 {@code record} 요청 DTO를 중첩 브래킷 {@code application/x-www-form-urlencoded} 페이로드로
 * 변환하는 내부 인코더를 제공하는 패키지입니다.
 */
package com.nebp.pginterface.v2.provider.stripe.client;
