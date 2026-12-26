/**
 * 토스페이먼츠 REST API 호출 시 전송되는 최상위 요청 본문({@code *Request}) 불변
 * {@code record} 패키지입니다.
 *
 * <p>모든 요청 타입은 {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 선언하며,
 * 생략 가능한 선택 필드는 {@code @JsonInclude(JsonInclude.Include.NON_NULL)}로 직렬화합니다.
 * 민감 인증정보({@code authKey} 등)를 보유한 레코드는 {@code toString()}에서 마스킹 처리합니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.request;
