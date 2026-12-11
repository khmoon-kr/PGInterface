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

/**
 * 격리 구성된 {@code v2TossPaymentsRestClient}를 사용해 토스페이먼츠 v2 REST API를 직접 호출하는
 * HTTP 클라이언트 컴포넌트입니다.
 *
 * <p>일반결제 승인, 빌링키 발급, 빌링키 결제 승인, 결제 취소 및 주문 번호 기반 거래 조회 엔드포인트를
 * 제공하며, 경로 변수 검증, {@code Idempotency-Key} 헤더 부여 및 오류 응답의 {@link TossApiException} 변환을
 * 수행합니다.
 */
@Component("v2TossPaymentsClient")
public class TossPaymentsClient {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 토스페이먼츠 전용 {@link RestClient}와 JSON 오류 역직렬화용 {@link ObjectMapper}를 주입받아
     * 클라이언트를 초기화합니다.
     *
     * @param restClient {@code v2TossPaymentsRestClient} 한정자로 주입되는 전용 {@link RestClient}
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     */
    public TossPaymentsClient(
            @Qualifier("v2TossPaymentsRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    /**
     * 결제창 인증이 완료된 일반결제를 승인하기 위해 {@code POST /v1/payments/confirm}을 호출합니다.
     *
     * @param request 결제 승인 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 승인 결과 {@link TossPaymentResponse}
     */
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

    /**
     * 1회성 {@code authKey}를 이용해 자동결제용 빌링키를 발급받기 위해
     * {@code POST /v1/billing/authorizations/issue}를 호출합니다.
     *
     * @param request 빌링키 발급 요청 DTO
     * @return 발급된 빌링키 및 결제수단 상세 {@link TossBillingIssueResponse}
     */
    public TossBillingIssueResponse issueBillingKey(TossBillingIssueRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        return restClient.post()
                .uri("/v1/billing/authorizations/issue")
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossBillingIssueResponse.class);
    }

    /**
     * 발급받은 빌링키로 자동결제를 승인하기 위해 {@code POST /v1/billing/{billingKey}}를 호출합니다.
     *
     * @param billingKey 복호화된 평문 빌링키(호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 빌링 결제 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 결제 승인 결과 {@link TossPaymentResponse}
     */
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

    /**
     * 기존 승인 거래의 전액 또는 부분 취소를 요청하기 위해
     * {@code POST /v1/payments/{paymentKey}/cancel}을 호출합니다.
     *
     * @param paymentKey 취소할 거래의 PG 결제 키(호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 취소 사유 및 금액을 담은 {@link TossCancelRequest}
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 취소 반영 결과 {@link TossPaymentResponse}
     */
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

    /**
     * 가맹점 주문 번호 기준으로 PG 거래 현재 상태를 조회하기 위해
     * {@code GET /v1/payments/orders/{orderId}}를 호출합니다.
     *
     * @param orderId 조회할 주문 번호(호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 조회된 거래 상태 {@link TossPaymentResponse}
     */
    public TossPaymentResponse getPaymentByOrderId(String orderId) {
        requireSafePathSegment(orderId, "orderId");
        return restClient.get()
                .uri("/v1/payments/orders/{orderId}", orderId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentResponse.class);
    }

    /**
     * 멱등 키 문자열이 비어 있지 않은 경우 요청 헤더에 {@code Idempotency-Key}를 설정합니다.
     *
     * @param headers 수정할 HTTP 요청 헤더
     * @param idempotencyKey 설정할 멱등 키 문자열
     */
    private void applyIdempotencyKey(HttpHeaders headers, String idempotencyKey) {
        if (StringUtils.hasText(idempotencyKey)) {
            headers.set(IDEMPOTENCY_KEY_HEADER, idempotencyKey);
        }
    }

    /**
     * URI 경로 변수에 삽입할 값이 공백, 슬래시({@code /}, {@code \}), 경로 탐색({@code ..}) 또는
     * 제어 문자를 포함하지 않는 안전한 단일 세그먼트인지 검증합니다.
     *
     * @param value 검증할 경로 변수 값
     * @param fieldName 예외 메시지 표기용 필드명
     */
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

    /**
     * HTTP 오류 응답 본문을 {@link TossErrorResponse}로 파싱하거나 민감정보를 마스킹한 뒤
     * {@link TossApiException}으로 변환해 발생시킵니다.
     *
     * @param request 실패한 HTTP 요청
     * @param response PG 오류 응답
     * @throws IOException 응답 스트림 읽기 중 오류가 발생한 경우
     */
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
