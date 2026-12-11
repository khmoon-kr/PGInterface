/**
 * 격리된 기반 {@code RestClient}와 {@code RestClientFactory}를 사용해 토스페이먼츠 REST API를 1:1로 호출하고,
 * 요청별 {@code BasicAuth} 동적 적용, {@code PathSegmentValidator} 경로 검증, {@code Idempotency-Key}
 * 헤더 부여, 오류 응답 역직렬화 및 전송 장애 예외 마스킹을 담당하는 HTTP 클라이언트 패키지입니다.
 */
package com.nebp.pginterface.v2.provider.tosspayments.client;
