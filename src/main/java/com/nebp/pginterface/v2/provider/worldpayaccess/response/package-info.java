/**
 * 월드페이 엑세스(Worldpay Access) Payments API가 반환하는 최상위 응답 본문 및 오류 본문(Response DTO)
 * 불변 레코드를 정의하는 패키지입니다.
 *
 * <p>모든 최상위 타입은 {@code WorldpayAccess*Response} 네이밍 규칙과 Java {@code record},
 * {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 준수하며, 컬렉션·맵 필드에 대해 방어적 불변 복사를 수행합니다.
 */
package com.nebp.pginterface.v2.provider.worldpayaccess.response;
