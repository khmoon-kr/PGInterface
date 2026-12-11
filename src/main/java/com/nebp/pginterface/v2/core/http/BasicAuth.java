package com.nebp.pginterface.v2.core.http;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

/**
 * HTTP Basic {@code Authorization} 인증 정보({@code username}, {@code password})를 표현하는
 * 불변 레코드입니다.
 *
 * <p>토스페이먼츠처럼 시크릿 키를 {@code username}으로 두고 {@code password}를 빈 문자열로
 * 전송하는 방식과, 일반 {@code username:password} 조합 방식을 모두 지원합니다.
 * {@link #toString()}은 {@code username}과 {@code password}를 모두 {@code [MASKED]}로 출력합니다.
 *
 * @param username Basic 인증 사용자명 또는 API 시크릿 키(필수, 콜론·공백·제어문자 불가)
 * @param password Basic 인증 비밀번호({@code null}인 경우 빈 문자열로 정규화, 제어문자 불가)
 */
public record BasicAuth(String username, String password) implements HttpAuth {

    /**
     * 사용자명과 비밀번호의 유효성을 검증하고 {@code null} 비밀번호를 빈 문자열로 정규화합니다.
     */
    public BasicAuth {
        validateUsername(username);
        password = (password != null) ? password : "";
        validatePassword(password);
    }

    /**
     * 사용자명(예: 토스페이먼츠 시크릿 키) 단독으로 구성되고 비밀번호가 빈 문자열인
     * {@link BasicAuth} 인스턴스를 생성합니다.
     *
     * @param username Basic 인증 사용자명 또는 API 시크릿 키
     * @return 비밀번호가 빈 문자열인 {@link BasicAuth}
     */
    public static BasicAuth of(String username) {
        return new BasicAuth(username, "");
    }

    /**
     * 사용자명과 비밀번호 조합으로 {@link BasicAuth} 인스턴스를 생성합니다.
     *
     * @param username Basic 인증 사용자명
     * @param password Basic 인증 비밀번호
     * @return {@link BasicAuth} 인스턴스
     */
    public static BasicAuth of(String username, String password) {
        return new BasicAuth(username, password);
    }

    /**
     * 대상 HTTP 헤더에 UTF-8 기반 {@code Authorization: Basic ...} 헤더를 설정합니다.
     *
     * @param headers 인증 헤더를 적용할 {@link HttpHeaders}
     */
    @Override
    public void apply(HttpHeaders headers) {
        Objects.requireNonNull(headers, "headers must not be null");
        headers.setBasicAuth(username, password, StandardCharsets.UTF_8);
    }

    /**
     * 로그나 디버그 출력 시 평문 인증 자격 증명이 노출되지 않도록
     * {@code username}과 {@code password}를 모두 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @return 자격 증명이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "BasicAuth[username=[MASKED], password=[MASKED]]";
    }

    /**
     * Basic 인증 사용자명에 빈 값, 콜론({@code :}), 공백 또는 ISO 제어 문자가 없는지 검증합니다.
     *
     * @param username 검증할 사용자명
     */
    private static void validateUsername(String username) {
        if (!StringUtils.hasText(username) || username.indexOf(':') >= 0) {
            throw new IllegalArgumentException("username contains invalid characters or is blank");
        }
        for (int i = 0; i < username.length(); i++) {
            char ch = username.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                throw new IllegalArgumentException("username contains invalid characters or is blank");
            }
        }
    }

    /**
     * Basic 인증 비밀번호에 ISO 제어 문자가 포함되지 않았는지 검증합니다.
     *
     * @param password 검증할 비밀번호 문자열
     */
    private static void validatePassword(String password) {
        for (int i = 0; i < password.length(); i++) {
            if (Character.isISOControl(password.charAt(i))) {
                throw new IllegalArgumentException("password contains invalid control characters");
            }
        }
    }
}
