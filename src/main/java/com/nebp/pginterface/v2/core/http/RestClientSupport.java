package com.nebp.pginterface.v2.core.http;

import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;

/**
 * 프로바이더 클라이언트가 공통으로 사용하는 HTTP 호출 실행, 전송 예외 변환,
 * 안전한 선택 헤더 설정 및 오류 응답 본문 판독·마스킹 헬퍼 유틸리티 클래스입니다.
 */
public final class RestClientSupport {

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private RestClientSupport() {
    }

    /**
     * HTTP 호출을 실행하고 네트워크·타임아웃 장애({@link RestClientException}) 발생 시
     * 전달된 매퍼를 통해 공급사 전송 예외({@link ExternalTransportException} 하위 타입)로 변환합니다.
     *
     * @param action 실제 {@link org.springframework.web.client.RestClient} 호출 람다(필수)
     * @param transportMapper {@link RestClientException}을 전송 예외로 변환하는 함수(필수)
     * @param <T> 응답 반환 타입
     * @return 호출 결과 객체
     */
    public static <T> T execute(
            Supplier<T> action,
            Function<RestClientException, ? extends ExternalTransportException> transportMapper
    ) {
        Objects.requireNonNull(action, "action must not be null");
        Objects.requireNonNull(transportMapper, "transportMapper must not be null");
        try {
            return action.get();
        } catch (RestClientException ex) {
            throw transportMapper.apply(ex);
        }
    }

    /**
     * 응답 본문이 없는 HTTP 호출을 실행하고 {@link RestClientException} 발생 시
     * 전달된 매퍼를 통해 공급사 전송 예외로 변환합니다.
     *
     * @param action 본문 없는 {@link org.springframework.web.client.RestClient} 호출 람다(필수)
     * @param transportMapper {@link RestClientException}을 전송 예외로 변환하는 함수(필수)
     */
    public static void executeVoid(
            Runnable action,
            Function<RestClientException, ? extends ExternalTransportException> transportMapper
    ) {
        Objects.requireNonNull(action, "action must not be null");
        Objects.requireNonNull(transportMapper, "transportMapper must not be null");
        try {
            action.run();
        } catch (RestClientException ex) {
            throw transportMapper.apply(ex);
        }
    }

    /**
     * 헤더 값이 비어 있지 않은 경우에만 CRLF·ISO 제어문자를 검증한 뒤 대상 {@link HttpHeaders}에 설정합니다.
     *
     * @param headers 수정할 HTTP 헤더 객체(필수)
     * @param headerName 설정할 헤더 이름(필수)
     * @param headerValue 설정할 헤더 값(공백·{@code null} 시 생략)
     * @throws IllegalArgumentException 헤더 이름이 유효하지 않거나 헤더 값에 제어문자가 포함된 경우
     */
    public static void applyHeaderIfHasText(HttpHeaders headers, String headerName, String headerValue) {
        Objects.requireNonNull(headers, "headers must not be null");
        if (!StringUtils.hasText(headerName)) {
            throw new IllegalArgumentException("headerName must not be blank");
        }
        if (!StringUtils.hasText(headerValue)) {
            return;
        }
        for (int i = 0; i < headerValue.length(); i++) {
            if (Character.isISOControl(headerValue.charAt(i))) {
                throw new IllegalArgumentException(headerName + " header contains invalid control characters");
            }
        }
        headers.set(headerName, headerValue);
    }

    /**
     * {@link ClientHttpResponse} 본문 스트림을 바이트 배열로 안전하게 읽어 반환합니다.
     *
     * @param response 본문을 읽을 HTTP 응답
     * @return 응답 본문 바이트 배열(응답 또는 스트림이 {@code null}이면 빈 배열)
     * @throws IOException 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     */
    public static byte[] readBodyBytes(ClientHttpResponse response) throws IOException {
        if (response == null) {
            return new byte[0];
        }
        InputStream stream = response.getBody();
        return (stream != null) ? StreamUtils.copyToByteArray(stream) : new byte[0];
    }

    /**
     * 비정형 HTTP 오류 응답 본문(또는 상태 텍스트)을 UTF-8로 변환하고
     * 지정된 {@link SensitiveDataMasker}로 마스킹한 문자열을 반환합니다.
     *
     * @param response 오류 HTTP 응답
     * @param bodyBytes 미리 읽은 응답 본문 바이트 배열
     * @param masker 적용할 {@link SensitiveDataMasker}({@code null}이면 {@link SensitiveDataMasker#standard()})
     * @return 민감정보가 마스킹된 오류 텍스트(없으면 빈 문자열)
     * @throws IOException 상태 텍스트 조회 중 I/O 오류가 발생한 경우
     */
    public static String extractMaskedErrorText(
            ClientHttpResponse response,
            byte[] bodyBytes,
            SensitiveDataMasker masker
    ) throws IOException {
        SensitiveDataMasker effectiveMasker = (masker != null) ? masker : SensitiveDataMasker.standard();
        if (bodyBytes != null && bodyBytes.length > 0) {
            String rawBody = new String(bodyBytes, StandardCharsets.UTF_8);
            if (StringUtils.hasText(rawBody)) {
                return effectiveMasker.maskFreeText(rawBody);
            }
        }
        String statusText = (response != null) ? response.getStatusText() : null;
        return StringUtils.hasText(statusText) ? effectiveMasker.maskFreeText(statusText) : "";
    }
}
