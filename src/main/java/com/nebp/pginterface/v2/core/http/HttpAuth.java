package com.nebp.pginterface.v2.core.http;

import java.util.Objects;
import org.springframework.http.HttpHeaders;

/**
 * HTTP 요청 시 인증 헤더({@code Authorization}, {@code X-Api-Key} 등)를 동적으로 주입하기 위한
 * 확장 가능한 HTTP 인증 전략 인터페이스입니다.
 *
 * <p>멀티 스토어·멀티 테넌트 환경에서 {@link RestClientFactory}와 결합해 동일한 기반
 * {@link org.springframework.web.client.RestClient} 인스턴스(하부 커넥션 풀·인터셉터)를
 * 재사용하면서 요청 단위로 서로 다른 인증 전략({@link BasicAuth}, {@link BearerAuth},
 * {@link HeaderAuth} 및 프로바이더 전용 구현체)을 적용하거나 {@link #andThen(HttpAuth)}로 조합할 수 있습니다.
 */
public interface HttpAuth {

    /**
     * 대상 HTTP 요청 헤더에 현재 인증 전략에 맞는 인증 헤더를 설정합니다.
     *
     * @param headers 인증 헤더를 적용할 {@link HttpHeaders}
     */
    void apply(HttpHeaders headers);

    /**
     * 현재 인증 전략 적용 직후 추가 인증 전략을 연속으로 적용하는 합성 {@link HttpAuth}를 반환합니다.
     *
     * <p>다중 헤더 인증(예: 클라이언트 ID·시크릿 쌍)이 필요한 프로바이더에서 활용합니다.
     *
     * @param next 이어서 적용할 {@link HttpAuth} 전략(필수)
     * @return 두 인증 전략을 순차 적용하는 합성 {@link HttpAuth}
     * @throws NullPointerException {@code next}가 {@code null}인 경우
     */
    default HttpAuth andThen(HttpAuth next) {
        Objects.requireNonNull(next, "next must not be null");
        return headers -> {
            apply(headers);
            next.apply(headers);
        };
    }
}
