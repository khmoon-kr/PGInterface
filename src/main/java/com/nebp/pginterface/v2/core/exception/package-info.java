/**
 * 외부 REST API 서버가 반환한 {@code 4xx}/{@code 5xx} HTTP 오류 응답 예외({@link com.nebp.pginterface.v2.core.exception.ExternalApiException})와
 * 네트워크·타임아웃 전송 장애 시 지정된 마스킹 정책으로 예외 메시지와 원인 예외 트리를 정화해 전달하는
 * {@link com.nebp.pginterface.v2.core.exception.ExternalTransportException}을 정의하는 공통 예외 패키지입니다.
 */
package com.nebp.pginterface.v2.core.exception;
