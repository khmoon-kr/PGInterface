/**
 * 월드페이 WPG(Worldwide Payment Gateway) 요청·응답 레코드에서 공통 참조하거나 중첩되는
 * 하위 도메인 모델(금액, 카드·토큰 수단, 주소, 세션·브라우저, Stored Credentials, 3DS Flex 옵션·챌린지,
 * 승인·토큰 결과 등)을 정의하는 패키지입니다.
 *
 * <p>모든 최상위 타입은 {@code WorldpayWpg*} 접두사를 사용하는 불변 Java {@code record}로 작성되며,
 * 카드번호·CVC·토큰 ID·3DS 페이로드 등 민감 필드는 {@code toString()}에서 {@code [MASKED]}로 출력합니다.
 */
package com.nebp.pginterface.v2.provider.worldpaywpg.model;
