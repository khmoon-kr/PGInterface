/**
 * 토스페이먼츠 요청({@code request}) 및 응답({@code response}) 레코드 내부에 중첩되거나
 * 양쪽에서 공통으로 참조되는 하위 객체({@code *Info}, {@code *Detail} 등) 불변
 * {@code record} 모델 패키지입니다.
 *
 * <p>모든 하위 모델 타입은 {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 선언하여
 * API 스펙 필드 추가 시 역직렬화 호환성을 유지합니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.model;
