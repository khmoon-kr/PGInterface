/**
 * 특정 PG 공급사에 종속되지 않는 범용 HTTP 클라이언트 인프라({@code RestClientFactory}, {@code RestClientOptions},
 * {@code RestClientSupport}, {@code HttpAuth}·{@code BasicAuth}·{@code BearerAuth}·{@code HeaderAuth},
 * {@code RestClientLoggingInterceptor}), API·전송 예외 및 보안 마스킹·경로·액션 URI 검증 유틸리티
 * ({@code SensitiveDataMasker}, {@code PathSegmentValidator}, {@code ActionUriValidator})를
 * 포함하는 코어 계층 루트 패키지입니다.
 *
 * <p>아키텍처 단방향 원칙에 따라 {@code v2.core} 하위 패키지는 절대
 * {@code v2.provider.*} 패키지를 참조하지 않습니다.
 */
package com.nebp.pginterface.v2.core;
