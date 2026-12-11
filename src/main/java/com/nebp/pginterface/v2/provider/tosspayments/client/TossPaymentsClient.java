package com.nebp.pginterface.v2.provider.tosspayments.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsErrorResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsPaymentResponse;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsTransportException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 격리 구성된 {@code v2TossPaymentsRestClient}와 {@link RestClientFactory}를 사용해 토스페이먼츠 v2
 * REST API를 1:1로 호출하는 HTTP 클라이언트 컴포넌트입니다.
 *
 * <p>멀티 스토어 환경에서 요청마다 전달받은 {@link BasicAuth}로 {@link RestClientFactory#withBasicAuth}를
 * 통해 인증 클라이언트를 파생시켜 일반결제 승인, 빌링키 발급, 빌링키 결제 승인, 결제 취소, 주문 번호 기반
 * 거래 조회를 수행하며, {@link PathSegmentValidator} 경로 변수 검증, {@code Idempotency-Key} 헤더 부여,
 * HTTP 오류의 {@link TossPaymentsApiException} 변환 및 전송 장애의 마스킹된
 * {@link TossPaymentsTransportException} 변환을 처리합니다.
 *
 * @see <a href="https://docs.tosspayments.com/reference">토스페이먼츠 개발자센터 - 코어 API 레퍼런스</a>
 * @see <a href="https://docs.tosspayments.com/reference/using-api/authorization">토스페이먼츠 개발자센터 - 인증 및 기타 헤더 설정</a>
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
     * @param restClient {@code v2TossPaymentsRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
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
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param request 결제 승인 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 승인 결과 {@link TossPaymentsPaymentResponse}
     * @see <a href="https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8">토스페이먼츠 API 문서 - 결제 승인 (POST /v1/payments/confirm)</a>
     */
    public TossPaymentsPaymentResponse confirm(
            BasicAuth auth,
            TossPaymentsConfirmRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        Objects.requireNonNull(request, "request must not be null");
        return executeRequest("confirm", () -> authenticatedClient.post()
                .uri("/v1/payments/confirm")
                .headers(headers -> applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 1회성 {@code authKey}를 이용해 자동결제용 빌링키를 발급받기 위해
     * {@code POST /v1/billing/authorizations/issue}를 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param request 빌링키 발급 요청 DTO
     * @return 발급된 빌링키 및 결제수단 상세 {@link TossPaymentsBillingIssueResponse}
     * @see <a href="https://docs.tosspayments.com/reference#%EC%9D%B8%EC%A6%9D-%EC%A0%95%EB%B3%B4authkey%EB%A1%9C-%EB%B9%8C%EB%A7%81%ED%82%A4-%EB%B0%9C%EA%B8%89">토스페이먼츠 API 문서 - 인증 정보(authKey)로 빌링키 발급 (POST /v1/billing/authorizations/issue)</a>
     */
    public TossPaymentsBillingIssueResponse issueBillingKey(
            BasicAuth auth,
            TossPaymentsBillingIssueRequest request
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        Objects.requireNonNull(request, "request must not be null");
        return executeRequest("issueBillingKey", () -> authenticatedClient.post()
                .uri("/v1/billing/authorizations/issue")
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentsBillingIssueResponse.class));
    }

    /**
     * 발급받은 빌링키로 자동결제를 승인하기 위해 {@code POST /v1/billing/{billingKey}}를 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param billingKey 평문 빌링키(호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 빌링 결제 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 결제 승인 결과 {@link TossPaymentsPaymentResponse}
     * @see <a href="https://docs.tosspayments.com/reference#%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8">토스페이먼츠 API 문서 - 자동결제 승인 (POST /v1/billing/{billingKey})</a>
     */
    public TossPaymentsPaymentResponse chargeBilling(
            BasicAuth auth,
            String billingKey,
            TossPaymentsBillingChargeRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeBillingKey = PathSegmentValidator.requireSafe(billingKey, "billingKey");
        Objects.requireNonNull(request, "request must not be null");
        return executeRequest("chargeBilling", () -> authenticatedClient.post()
                .uri("/v1/billing/{billingKey}", safeBillingKey)
                .headers(headers -> applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 기존 승인 거래의 전액 또는 부분 취소를 요청하기 위해
     * {@code POST /v1/payments/{paymentKey}/cancel}을 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param paymentKey 취소할 거래의 PG 결제 키(호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 취소 사유 및 금액을 담은 {@link TossPaymentsCancelRequest}
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 취소 반영 결과 {@link TossPaymentsPaymentResponse}
     * @see <a href="https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%B7%A8%EC%86%8C">토스페이먼츠 API 문서 - 결제 취소 (POST /v1/payments/{paymentKey}/cancel)</a>
     */
    public TossPaymentsPaymentResponse cancel(
            BasicAuth auth,
            String paymentKey,
            TossPaymentsCancelRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safePaymentKey = PathSegmentValidator.requireSafe(paymentKey, "paymentKey");
        Objects.requireNonNull(request, "request must not be null");
        return executeRequest("cancel", () -> authenticatedClient.post()
                .uri("/v1/payments/{paymentKey}/cancel", safePaymentKey)
                .headers(headers -> applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 가맹점 주문 번호 기준으로 PG 거래 현재 상태를 조회하기 위해
     * {@code GET /v1/payments/orders/{orderId}}를 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param orderId 조회할 주문 번호(호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 조회된 거래 상태 {@link TossPaymentsPaymentResponse}
     * @see <a href="https://docs.tosspayments.com/reference#orderid%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C">토스페이먼츠 API 문서 - orderId로 결제 조회 (GET /v1/payments/orders/{orderId})</a>
     */
    public TossPaymentsPaymentResponse getPaymentByOrderId(BasicAuth auth, String orderId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeOrderId = PathSegmentValidator.requireSafe(orderId, "orderId");
        return executeRequest("getPaymentByOrderId", () -> authenticatedClient.get()
                .uri("/v1/payments/orders/{orderId}", safeOrderId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 토스페이먼츠 API 호출을 실행하고 네트워크·타임아웃 등 전송 장애({@link RestClientException}) 발생 시
     * 민감정보를 마스킹한 {@link TossPaymentsTransportException}으로 변환합니다.
     *
     * @param operation 실행 중인 API 작업명
     * @param action 실제 {@link RestClient} 호출 람다
     * @param <T> 역직렬화 응답 타입
     * @return 토스페이먼츠 API 응답 DTO
     */
    private <T> T executeRequest(String operation, Supplier<T> action) {
        try {
            return action.get();
        } catch (TossPaymentsApiException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw TossPaymentsTransportException.from(operation, ex);
        }
    }

    /**
     * 멱등 키 문자열이 비어 있지 않은 경우에만 요청 헤더에 {@code Idempotency-Key}를 지정합니다.
     *
     * @param headers 수정할 HTTP 요청 헤더
     * @param idempotencyKey 설정할 멱등 키 문자열(선택)
     */
    private static void applyIdempotencyKey(HttpHeaders headers, String idempotencyKey) {
        if (StringUtils.hasText(idempotencyKey)) {
            headers.set(IDEMPOTENCY_KEY_HEADER, idempotencyKey);
        }
    }


    /**
     * HTTP 오류 응답 본문을 {@link TossPaymentsErrorResponse}로 파싱하거나 민감정보를 마스킹한 뒤
     * {@link TossPaymentsApiException}으로 변환해 발생시킵니다.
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
                TossPaymentsErrorResponse errorResponse =
                        objectMapper.readValue(bodyBytes, TossPaymentsErrorResponse.class);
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

        throw new TossPaymentsApiException(status, errorCode, errorMessage);
    }
}
