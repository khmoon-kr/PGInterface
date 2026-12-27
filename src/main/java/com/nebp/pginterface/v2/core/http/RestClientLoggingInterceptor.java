package com.nebp.pginterface.v2.core.http;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

/**
 * HTTP 요청·응답 로깅 시 인증·민감 헤더, URI 경로, JSON·XML 본문 및 전송 오류 텍스트를
 * 지정된 {@link SensitiveDataMasker} 정책으로 일관 마스킹하는 범용 {@link ClientHttpRequestInterceptor}입니다.
 *
 * <p>응답 본문 로깅 후에도 {@link org.springframework.web.client.RestClient}의 본문 역직렬화가
 * 정상 동작하도록 응답 스트림을 메모리에 버퍼링해 재독 가능하게 감싸며, 로그 본문 출력만
 * 최대 {@value #MAX_LOG_BODY_LENGTH}자로 제한해 대용량 조회 응답의 로그 폭주를 방지합니다.
 */
public class RestClientLoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RestClientLoggingInterceptor.class);
    private static final int MAX_LOG_BODY_LENGTH = 16_384;
    private static final String TRUNCATED_SUFFIX = "...(truncated)";

    private final String clientName;
    private final SensitiveDataMasker masker;

    /**
     * 표준 마스킹 정책({@link SensitiveDataMasker#standard()})을 적용하는 로깅 인터셉터를 생성합니다.
     *
     * @param clientName 로그 메시지에 표기할 클라이언트 식별 이름
     */
    public RestClientLoggingInterceptor(String clientName) {
        this(clientName, SensitiveDataMasker.standard());
    }

    /**
     * 지정된 클라이언트 식별 이름과 {@link SensitiveDataMasker} 정책을 사용하는 로깅 인터셉터를 생성합니다.
     *
     * @param clientName 로그 메시지에 표기할 클라이언트 식별 이름
     * @param masker 적용할 마스킹 정책({@code null}이면 {@link SensitiveDataMasker#standard()} 사용)
     */
    public RestClientLoggingInterceptor(String clientName, SensitiveDataMasker masker) {
        if (!StringUtils.hasText(clientName)) {
            throw new IllegalArgumentException("clientName must not be blank");
        }
        this.clientName = clientName;
        this.masker = (masker != null) ? masker : SensitiveDataMasker.standard();
    }

    /**
     * HTTP 요청과 응답(또는 전송 예외)을 가로채 민감정보를 마스킹한 뒤 소요 시간과 함께 로그에 기록합니다.
     *
     * @param request 실행할 HTTP 요청
     * @param body 요청 본문 바이트 배열
     * @param execution 다음 체인 실행기
     * @return 본문 재독이 가능하도록 버퍼링된 {@link ClientHttpResponse}
     * @throws IOException 하위 네트워크 통신 또는 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     */
    @Override
    public ClientHttpResponse intercept(
            HttpRequest request,
            byte[] body,
            ClientHttpRequestExecution execution
    ) throws IOException {
        String maskedUri = masker.maskUri(request.getURI());
        logRequest(request, maskedUri, body);

        long startNanos = System.nanoTime();
        ClientHttpResponse response;
        try {
            response = execution.execute(request, body);
        } catch (IOException ex) {
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
            log.warn(
                    "{} Transport Error: {} {} durationMs={} error={}",
                    clientName,
                    request.getMethod(),
                    maskedUri,
                    elapsedMs,
                    masker.maskFreeText(ex.getMessage())
            );
            throw ex;
        }

        BufferedClientHttpResponse bufferedResponse = new BufferedClientHttpResponse(response);
        logResponse(request, maskedUri, bufferedResponse, startNanos);
        return bufferedResponse;
    }

    /**
     * HTTP 요청의 민감 헤더·URI 경로·JSON/XML 본문을 마스킹해 INFO 로그로 기록합니다.
     *
     * @param request 실행할 HTTP 요청
     * @param maskedUri 마스킹된 URI 문자열
     * @param body 요청 본문 바이트 배열
     */
    private void logRequest(HttpRequest request, String maskedUri, byte[] body) {
        if (!log.isInfoEnabled()) {
            return;
        }
        Map<String, List<String>> maskedHeaders = masker.maskHeaders(request.getHeaders());
        String maskedRequestBody = truncateBody(masker.maskBody(new String(body, StandardCharsets.UTF_8)));
        log.info(
                "{} Request: {} {} headers={} body={}",
                clientName,
                request.getMethod(),
                maskedUri,
                maskedHeaders,
                maskedRequestBody
        );
    }

    /**
     * 버퍼링된 HTTP 응답의 상태 코드, 소요 시간 및 마스킹된 본문을 INFO 로그로 기록합니다.
     *
     * @param request 완료된 HTTP 요청
     * @param maskedUri 마스킹된 URI 문자열
     * @param bufferedResponse 본문이 버퍼링된 HTTP 응답
     * @param startNanos 요청 시작 나노초 시각
     * @throws IOException 응답 상태 코드 조회 중 오류가 발생한 경우
     */
    private void logResponse(
            HttpRequest request,
            String maskedUri,
            BufferedClientHttpResponse bufferedResponse,
            long startNanos
    ) throws IOException {
        if (!log.isInfoEnabled()) {
            return;
        }
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
        String maskedResponseBody = truncateBody(masker.maskBody(bufferedResponse.bodyAsString()));
        log.info(
                "{} Response: {} {} status={} durationMs={} body={}",
                clientName,
                request.getMethod(),
                maskedUri,
                bufferedResponse.getStatusCode().value(),
                elapsedMs,
                maskedResponseBody
        );
    }

    /**
     * 마스킹된 로그 본문이 최대 출력 길이를 초과하면 말미에 생략 표시를 붙여 잘라냅니다.
     *
     * @param body 마스킹이 완료된 본문 문자열
     * @return 길이 상한이 적용된 로그용 문자열
     */
    private static String truncateBody(String body) {
        if (body.length() <= MAX_LOG_BODY_LENGTH) {
            return body;
        }
        return body.substring(0, MAX_LOG_BODY_LENGTH) + TRUNCATED_SUFFIX;
    }

    /**
     * 로깅 인터셉터가 응답 본문을 읽은 뒤에도 {@code RestClient} 본문 컨버터가 동일 스트림을
     * 다시 읽을 수 있도록 응답 바이트를 메모리에 보관하는 {@link ClientHttpResponse} 래퍼 클래스입니다.
     */
    private static final class BufferedClientHttpResponse implements ClientHttpResponse {

        private final ClientHttpResponse delegate;
        private final byte[] body;

        /**
         * 원본 응답 스트림을 바이트 배열로 읽어 메모리에 버퍼링합니다.
         *
         * @param delegate 원본 {@link ClientHttpResponse}
         * @throws IOException 응답 본문 스트림 복사 중 오류가 발생한 경우
         */
        private BufferedClientHttpResponse(ClientHttpResponse delegate) throws IOException {
            this.delegate = delegate;
            InputStream responseStream = delegate.getBody();
            this.body = (responseStream != null) ? StreamUtils.copyToByteArray(responseStream) : new byte[0];
        }

        /**
         * 버퍼링된 응답 바이트를 UTF-8 문자열로 디코딩해 반환합니다.
         *
         * @return UTF-8 응답 본문 문자열
         */
        private String bodyAsString() {
            return new String(this.body, StandardCharsets.UTF_8);
        }

        /**
         * 위임 대상 HTTP 응답의 상태 코드를 반환합니다.
         *
         * @return HTTP 상태 코드
         * @throws IOException 상태 코드 조회 중 오류가 발생한 경우
         */
        @Override
        public HttpStatusCode getStatusCode() throws IOException {
            return delegate.getStatusCode();
        }

        /**
         * 위임 대상 HTTP 응답의 상태 텍스트를 반환합니다.
         *
         * @return HTTP 상태 문구
         * @throws IOException 상태 텍스트 조회 중 오류가 발생한 경우
         */
        @Override
        public String getStatusText() throws IOException {
            return delegate.getStatusText();
        }

        /**
         * 위임 대상 HTTP 응답 리소스를 닫습니다.
         */
        @Override
        public void close() {
            delegate.close();
        }

        /**
         * 버퍼링된 바이트 배열을 감싼 새 {@link ByteArrayInputStream}을 반환해 반복 읽기를 지원합니다.
         *
         * @return 버퍼 기반 {@link InputStream}
         */
        @Override
        public InputStream getBody() {
            return new ByteArrayInputStream(this.body);
        }

        /**
         * 위임 대상 HTTP 응답 헤더를 반환합니다.
         *
         * @return 응답 {@link HttpHeaders}
         */
        @Override
        public HttpHeaders getHeaders() {
            return delegate.getHeaders();
        }
    }
}
