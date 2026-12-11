/**
 * 특정 PG 공급사에 종속되지 않는 범용 Spring {@code RestClient} 생성 팩토리({@code RestClientFactory}),
 * 연결·타임아웃 옵션({@code RestClientOptions}), 마스킹 로깅 인터셉터({@code RestClientLoggingInterceptor}) 및
 * HTTP {@code Authorization} 인증 모델({@code HttpAuth}, {@code BasicAuth}, {@code BearerAuth})을
 * 제공하는 코어 HTTP 인프라 패키지입니다.
 *
 * <p>아키텍처 단방향 원칙에 따라 {@code v2.core.http} 패키지는 {@code v2.provider.*}를
 * 참조하지 않습니다.
 */
package com.nebp.pginterface.v2.core.http;
