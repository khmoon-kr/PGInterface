package com.nebp.pginterface.v2.core.http;

import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

/**
 * HTTP Bearer {@code Authorization} 토큰 인증 정보를 표현하는 불변 레코드입니다.
 *
 * <p>{@link #toString()}은 토큰 평문이 로그나 예외 메시지로 노출되지 않도록
 * {@code [MASKED]}로 출력합니다.
 *
 * @param token Bearer 인증 토큰(필수, 공백·제어문자 불가)
 */
public record BearerAuth(String token) implements HttpAuth {

    /**
     * Bearer 토큰이 비어 있지 않고 공백 및 ISO 제어 문자를 포함하지 않는지 검증합니다.
     */
    public BearerAuth {
        validateToken(token);
    }

    /**
     * 주어진 액세스 토큰으로 {@link BearerAuth} 인스턴스를 생성합니다.
     *
     * @param token Bearer 액세스 토큰
     * @return {@link BearerAuth} 인스턴스
     */
    public static BearerAuth of(String token) {
        return new BearerAuth(token);
    }

    /**
     * 대상 HTTP 헤더에 {@code Authorization: Bearer <token>} 헤더를 설정합니다.
     *
     * @param headers 인증 헤더를 적용할 {@link HttpHeaders}
     */
    @Override
    public void apply(HttpHeaders headers) {
        Objects.requireNonNull(headers, "headers must not be null");
        headers.setBearerAuth(token);
    }

    /**
     * 로그나 디버그 출력 시 평문 Bearer 토큰이 노출되지 않도록 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @return 토큰이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "BearerAuth[token=[MASKED]]";
    }

    /**
     * Bearer 토큰에 빈 값, 공백 또는 ISO 제어 문자가 포함되지 않았는지 검증합니다.
     *
     * @param token 검증할 토큰 문자열
     */
    private static void validateToken(String token) {
        if (!StringUtils.hasText(token)) {
            throw new IllegalArgumentException("token must not be blank");
        }
        for (int i = 0; i < token.length(); i++) {
            char ch = token.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                throw new IllegalArgumentException("token contains invalid whitespace or control characters");
            }
        }
    }
}
