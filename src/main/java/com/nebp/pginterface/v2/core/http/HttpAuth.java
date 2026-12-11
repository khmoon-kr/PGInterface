package com.nebp.pginterface.v2.core.http;

import org.springframework.http.HttpHeaders;

/**
 * HTTP 요청 시 {@code Authorization} 헤더를 동적으로 주입하기 위한
 * 봉인된 HTTP 인증 전략 인터페이스입니다.
 *
 * <p>멀티 스토어·멀티 테넌트 환경에서 {@link RestClientFactory}와 결합해 동일한 기반
 * {@link org.springframework.web.client.RestClient} 인스턴스(하부 커넥션 풀·인터셉터)를
 * 재사용하면서 요청 단위로 서로 다른 인증 스킴({@link BasicAuth}, {@link BearerAuth})을
 * 적용할 수 있도록 합니다.
 */
public sealed interface HttpAuth permits BasicAuth, BearerAuth {

    /**
     * 대상 HTTP 요청 헤더에 현재 인증 스킴에 맞는 {@code Authorization} 헤더를 설정합니다.
     *
     * @param headers 인증 헤더를 적용할 {@link HttpHeaders}
     */
    void apply(HttpHeaders headers);
}
