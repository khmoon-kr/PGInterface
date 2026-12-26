/**
 * 토스페이먼츠 REST API 호출 결과로 반환되는 최상위 응답 및 오류 본문({@code *Response}) 불변
 * {@code record} 패키지입니다.
 *
 * <p>모든 응답 타입은 {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 선언하고,
 * 컬렉션 필드는 Compact 생성자에서 {@code List.copyOf(...)}로 방어적 복사합니다.
 * 민감 정보({@code billingKey} 등)를 보유한 레코드는 {@code toString()}에서 마스킹 처리합니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.response;
