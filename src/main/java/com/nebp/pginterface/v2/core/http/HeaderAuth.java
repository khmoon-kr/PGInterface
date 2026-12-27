package com.nebp.pginterface.v2.core.http;

import java.util.Objects;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

/**
 * 임의의 HTTP 헤더({@code X-Api-Key} 등) 또는 커스텀 {@code Authorization} 스킴 자격 증명을
 * 표현하는 불변 인증 레코드입니다.
 *
 * <p>{@link #toString()}은 헤더 값 평문이 로그나 예외 메시지에 노출되지 않도록
 * {@code [MASKED]}로 출력합니다.
 *
 * @param headerName 설정할 HTTP 헤더 이름(필수, 공백·콜론·제어문자 불가)
 * @param headerValue 설정할 HTTP 헤더 값(필수, 제어문자 불가)
 */
public record HeaderAuth(String headerName, String headerValue) implements HttpAuth {

    /**
     * 헤더 이름과 헤더 값의 빈 값 및 공백·콜론·ISO 제어문자 포함 여부를 검증합니다.
     */
    public HeaderAuth {
        validateHeaderName(headerName);
        validateHeaderValue(headerValue);
    }

    /**
     * 지정된 헤더 이름과 값으로 {@link HeaderAuth} 인스턴스를 생성합니다.
     *
     * @param headerName HTTP 헤더 이름
     * @param headerValue HTTP 헤더 값
     * @return {@link HeaderAuth} 인스턴스
     */
    public static HeaderAuth of(String headerName, String headerValue) {
        return new HeaderAuth(headerName, headerValue);
    }

    /**
     * 커스텀 인증 스킴과 자격 증명을 조합해 {@code Authorization: <scheme> <credential>} 형태의
     * {@link HeaderAuth} 인스턴스를 생성합니다.
     *
     * @param scheme 인증 스킴명(필수, 공백·콜론·제어문자 불가)
     * @param credential 인증 자격 증명 토큰(필수, 공백·제어문자 불가)
     * @return {@code Authorization} 헤더용 {@link HeaderAuth}
     */
    public static HeaderAuth ofAuthorizationScheme(String scheme, String credential) {
        validateToken(scheme, "scheme", true);
        validateToken(credential, "credential", false);
        return new HeaderAuth(HttpHeaders.AUTHORIZATION, scheme + " " + credential);
    }

    /**
     * 대상 HTTP 헤더에 지정된 이름과 자격 증명 값을 설정합니다.
     *
     * @param headers 인증 헤더를 적용할 {@link HttpHeaders}
     */
    @Override
    public void apply(HttpHeaders headers) {
        Objects.requireNonNull(headers, "headers must not be null");
        headers.set(headerName, headerValue);
    }

    /**
     * 로그나 디버그 출력 시 평문 자격 증명이 노출되지 않도록 헤더 값을 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @return 헤더 값이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "HeaderAuth[headerName=" + headerName + ", headerValue=[MASKED]]";
    }

    /**
     * HTTP 헤더 이름이 비어 있지 않으며 공백, 콜론({@code :}) 및 ISO 제어문자를 포함하지 않는지 검증합니다.
     *
     * @param name 검증할 HTTP 헤더 이름
     */
    private static void validateHeaderName(String name) {
        validateToken(name, "headerName", true);
    }

    /**
     * HTTP 헤더 값이 비어 있지 않으며 ISO 제어문자를 포함하지 않는지 검증합니다.
     *
     * @param value 검증할 HTTP 헤더 값
     */
    private static void validateHeaderValue(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("headerValue must not be blank");
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) {
                throw new IllegalArgumentException("headerValue contains invalid control characters");
            }
        }
    }

    /**
     * 토큰 문자열이 비어 있지 않고 공백, ISO 제어문자 및 선택적으로 콜론({@code :})을 포함하지 않는지 검증합니다.
     *
     * @param value 검증할 문자열
     * @param fieldName 예외 메시지에 표기할 필드명
     * @param forbidColon 콜론({@code :}) 포함 금지 여부
     */
    private static void validateToken(String value, String fieldName, boolean forbidColon) {
        if (!StringUtils.hasText(value) || (forbidColon && value.indexOf(':') >= 0)) {
            throw new IllegalArgumentException(fieldName + " contains invalid characters or is blank");
        }
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                throw new IllegalArgumentException(fieldName + " contains invalid characters or is blank");
            }
        }
    }
}
