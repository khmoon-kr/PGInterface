/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML Direct API 호출에 사용되는 최상위 요청(Request DTO)
 * 불변 레코드를 정의하는 패키지입니다.
 *
 * <p>모든 최상위 타입은 {@code WorldpayWpg*Request} 네이밍 규칙과 Java {@code record},
 * {@code @JsonIgnoreProperties(ignoreUnknown = true)}, {@code @JsonInclude(JsonInclude.Include.NON_NULL)}을
 * 준수하며 내부 XML 코덱에 의해 {@code paymentService} v1.4 XML로 변환됩니다.
 */
package com.nebp.pginterface.v2.provider.worldpaywpg.request;
