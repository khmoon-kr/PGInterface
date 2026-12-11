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

public class TossPaymentsLoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TossPaymentsLoggingInterceptor.class);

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

    private static final class BufferedClientHttpResponse implements ClientHttpResponse {

        private final ClientHttpResponse delegate;
        private final byte[] body;

        private BufferedClientHttpResponse(ClientHttpResponse delegate) throws IOException {
            this.delegate = delegate;
            InputStream responseStream = delegate.getBody();
            this.body = (responseStream != null) ? StreamUtils.copyToByteArray(responseStream) : new byte[0];
        }

        private String bodyAsString() {
            return new String(this.body, StandardCharsets.UTF_8);
        }

        @Override
        public HttpStatusCode getStatusCode() throws IOException {
            return delegate.getStatusCode();
        }

        @Override
        public String getStatusText() throws IOException {
            return delegate.getStatusText();
        }

        @Override
        public void close() {
            delegate.close();
        }

        @Override
        public InputStream getBody() {
            return new ByteArrayInputStream(this.body);
        }

        @Override
        public HttpHeaders getHeaders() {
            return delegate.getHeaders();
        }
    }
}
