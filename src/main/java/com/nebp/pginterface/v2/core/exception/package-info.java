/**
 * 외부 REST API 서버가 반환한 {@code 4xx}/{@code 5xx} HTTP 오류 응답 예외({@link com.nebp.pginterface.v2.core.exception.ExternalApiException})와
 * 네트워크·타임아웃 전송 장애 시 민감정보를 마스킹해 전달하는
 * {@link com.nebp.pginterface.v2.core.exception.ExternalTransportException}을 정의하는 공통 예외 패키지입니다.
 */
package com.nebp.pginterface.v2.core.exception;
