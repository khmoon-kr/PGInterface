package com.nebp.pginterface.v2.provider.tosspayments.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossErrorResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentResponse;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Component("v2TossPaymentsClient")
public class TossPaymentsClient {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public TossPaymentsClient(
            @Qualifier("v2TossPaymentsRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    public TossPaymentResponse confirm(TossConfirmRequest request, String idempotencyKey) {
        Objects.requireNonNull(request, "request must not be null");
        return restClient.post()
                .uri("/v1/payments/confirm")
                .headers(headers -> applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentResponse.class);
    }

    public TossBillingIssueResponse issueBillingKey(TossBillingIssueRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return restClient.post()
                .uri("/v1/billing/authorizations/issue")
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossBillingIssueResponse.class);
    }

    public TossPaymentResponse chargeBilling(
            String billingKey,
            TossBillingChargeRequest request,
            String idempotencyKey
    ) {
        requireSafePathSegment(billingKey, "billingKey");
        Objects.requireNonNull(request, "request must not be null");
        return restClient.post()
                .uri("/v1/billing/{billingKey}", billingKey)
                .headers(headers -> applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentResponse.class);
    }

    public TossPaymentResponse cancel(
            String paymentKey,
            TossCancelRequest request,
            String idempotencyKey
    ) {
        requireSafePathSegment(paymentKey, "paymentKey");
        Objects.requireNonNull(request, "request must not be null");
        return restClient.post()
                .uri("/v1/payments/{paymentKey}/cancel", paymentKey)
                .headers(headers -> applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentResponse.class);
    }

    public TossPaymentResponse getPaymentByOrderId(String orderId) {
        requireSafePathSegment(orderId, "orderId");
        return restClient.get()
                .uri("/v1/payments/orders/{orderId}", orderId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentResponse.class);
    }

    private void applyIdempotencyKey(HttpHeaders headers, String idempotencyKey) {
        if (StringUtils.hasText(idempotencyKey)) {
            headers.set(IDEMPOTENCY_KEY_HEADER, idempotencyKey);
        }
    }

    private static void requireSafePathSegment(String value, String fieldName) {
        if (!StringUtils.hasText(value)
                || value.contains("/")
                || value.contains("\\")
                || value.contains("..")) {
            throw new IllegalArgumentException(fieldName + " contains invalid path characters or is blank");
        }
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
                throw new IllegalArgumentException(fieldName + " contains invalid path characters or is blank");
            }
        }
    }

    private void handleErrorResponse(HttpRequest request, ClientHttpResponse response) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        InputStream responseStream = response.getBody();
        byte[] bodyBytes = (responseStream != null) ? StreamUtils.copyToByteArray(responseStream) : new byte[0];

        String errorCode = "HTTP_" + status.value();
        String errorMessage = response.getStatusText();

        if (bodyBytes.length > 0) {
            try {
                TossErrorResponse errorResponse = objectMapper.readValue(bodyBytes, TossErrorResponse.class);
                if (errorResponse != null) {
                    if (StringUtils.hasText(errorResponse.code())) {
                        errorCode = errorResponse.code();
                    }
                    if (StringUtils.hasText(errorResponse.message())) {
                        errorMessage = errorResponse.message();
                    }
                }
            } catch (Exception ignored) {
                String rawBody = new String(bodyBytes, StandardCharsets.UTF_8);
                if (StringUtils.hasText(rawBody)) {
                    errorMessage = SensitiveDataMasker.maskFreeText(rawBody);
                }
            }
        }

        throw new TossApiException(status, errorCode, errorMessage);
    }
}
