/**
 * 월드페이 엑세스(Worldpay Access) 요청·응답 레코드 내부에 중첩되거나 양쪽에서 공통으로 참조되는
 * 하위 도메인 모델(결제수단, 3DS 옵션·결과, 토큰, 금액, HATEOAS 링크, 검증 오류 상세 등)을
 * 정의하는 패키지입니다.
 *
 * <p>모든 최상위 타입은 {@code WorldpayAccess*} 접두사를 사용하는 불변 Java {@code record}로 작성되며
 * 민감 필드를 포함한 레코드는 {@code toString()}에서 평문 노출을 차단합니다.
 */
package com.nebp.pginterface.v2.provider.worldpayaccess.model;
