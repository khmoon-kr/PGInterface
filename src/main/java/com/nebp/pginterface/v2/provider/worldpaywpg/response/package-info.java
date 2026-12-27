/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML Direct API의 {@code <reply>} 응답을 역직렬화한
 * 최상위 응답(Response DTO) 불변 레코드를 정의하는 패키지입니다.
 *
 * <p>모든 최상위 타입은 {@code WorldpayWpg*Response} 네이밍 규칙과 Java {@code record},
 * {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 준수하며, 3DS 세션 유지를 위한
 * {@code machine} 쿠키 등 민감 필드는 {@code toString()}에서 마스킹합니다.
 */
package com.nebp.pginterface.v2.provider.worldpaywpg.response;
