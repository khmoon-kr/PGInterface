package com.nebp.pginterface.v2.provider.tosspayments.config;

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

/**
 * 토스페이먼츠 HTTP 요청·응답 로깅 시 인증 헤더, 빌링키 URI 경로, 민감 JSON 필드를
 * {@link SensitiveDataMasker}로 마스킹하는 {@link ClientHttpRequestInterceptor}입니다.
 *
 * <p>응답 본문 로깅 후에도 후속 역직렬화가 정상 동작하도록 응답 스트림을 메모리에 버퍼링해
 * 재독 가능하게 감쌉니다.
 */
public class TossPaymentsLoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TossPaymentsLoggingInterceptor.class);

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
        String maskedUri = SensitiveDataMasker.maskUri(request.getURI());
        Map<String, List<String>> maskedHeaders = SensitiveDataMasker.maskHeaders(request.getHeaders());
        String maskedRequestBody = SensitiveDataMasker.maskJsonBody(new String(body, StandardCharsets.UTF_8));

        log.info(
                "TossPayments Request: {} {} headers={} body={}",
                request.getMethod(),
                maskedUri,
                maskedHeaders,
                maskedRequestBody
        );

        long startNanos = System.nanoTime();
        ClientHttpResponse response;
        try {
            response = execution.execute(request, body);
        } catch (IOException ex) {
            long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
            log.warn(
                    "TossPayments Transport Error: {} {} durationMs={} error={}",
                    request.getMethod(),
                    maskedUri,
                    elapsedMs,
                    SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
            throw ex;
        }

        BufferedClientHttpResponse bufferedResponse = new BufferedClientHttpResponse(response);
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;
        String maskedResponseBody = SensitiveDataMasker.maskJsonBody(bufferedResponse.bodyAsString());

        log.info(
                "TossPayments Response: {} {} status={} durationMs={} body={}",
                request.getMethod(),
                maskedUri,
                bufferedResponse.getStatusCode().value(),
                elapsedMs,
                maskedResponseBody
        );

        return bufferedResponse;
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
