/**
 * 격리된 Spring {@code RestClient}를 사용해 토스페이먼츠 REST API를 1:1로 호출하고,
 * 요청별 동적 Basic 인증 헤더 주입, 경로 변수 검증, {@code Idempotency-Key} 헤더 부여,
 * 오류 응답 역직렬화 및 전송 장애 예외 마스킹을 담당하는 HTTP 클라이언트 패키지입니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.client;
