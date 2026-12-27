/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML API 호출 중 발생하는 HTTP 오류 및
 * HTTP 200 내 {@code <reply><error>} 응답 예외
 * ({@link com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException}),
 * 타임아웃·네트워크 장애 전송 예외
 * ({@link com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgTransportException}) 및
 * 표준 에러 코드 열거형
 * ({@link com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgErrorCode})을
 * 정의하는 패키지입니다.
 */
package com.nebp.pginterface.v2.provider.worldpaywpg.exception;
