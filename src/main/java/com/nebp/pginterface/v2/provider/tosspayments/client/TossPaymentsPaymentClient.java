package com.nebp.pginterface.v2.provider.tosspayments.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsTransportException;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsPaymentResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code tossPaymentsRestClient}를 사용해 토스페이먼츠 일반결제 승인, 결제 취소 및
 * 단건 조회({@code paymentKey}·{@code orderId}) REST API를 1:1로 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>빌링키 발급·자동결제 과금·빌링키 삭제 API는 {@link TossPaymentsBillingClient}로 분리되어 있으며,
 * 요청마다 전달받은 스토어별 {@link BasicAuth}와 {@link PathSegmentValidator} 경로 검증,
 * {@code Idempotency-Key} 조건부 헤더 및 마스킹된 예외 변환을 일관되게 적용합니다.
 *
 * @see <a href="https://docs.tosspayments.com/reference">토스페이먼츠 개발자센터 - 코어 API 레퍼런스</a>
 * @see <a href="https://docs.tosspayments.com/reference/using-api/authorization">토스페이먼츠 개발자센터 - 인증 및 기타 헤더 설정</a>
 * @see <a href="https://docs.tosspayments.com/reference/error-codes">토스페이먼츠 개발자센터 - API 에러 코드</a>
 */
@Component
public class TossPaymentsPaymentClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 토스페이먼츠 전용 {@link RestClient}와 JSON 오류 역직렬화용 {@link ObjectMapper}를 주입받아
     * 결제 클라이언트를 초기화합니다.
     *
     * @param restClient {@code tossPaymentsRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @see <a href="https://docs.tosspayments.com/reference/using-api/authorization#%EC%8B%9C%ED%81%AC%EB%A6%BF-%ED%82%A4%EB%A1%9C-%EC%9D%B8%EC%A6%9D%ED%95%98%EA%B8%B0">토스페이먼츠 개발자센터 - 시크릿 키로 인증하기</a>
     */
    public TossPaymentsPaymentClient(
            @Qualifier("tossPaymentsRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 결제창 인증이 완료된 결제({@code paymentKey})를 검증하고 최종 승인하기 위해
     * {@code POST /v1/payments/confirm}을 호출합니다(인증 완료 후 10분 이내 호출 필요).
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param request 결제 승인 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 승인 결과 {@link TossPaymentsPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8">토스페이먼츠 코어 API - 결제 승인 (POST /v1/payments/confirm)</a>
     * @see <a href="https://docs.tosspayments.com/reference/error-codes#%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8">토스페이먼츠 API 에러 코드 - 결제 승인</a>
     */
    public TossPaymentsPaymentResponse confirm(
            BasicAuth auth,
            TossPaymentsConfirmRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        Objects.requireNonNull(request, "request must not be null");
        return TossPaymentsClientSupport.execute("confirm", () -> authenticatedClient.post()
                .uri("/v1/payments/confirm")
                .headers(headers -> TossPaymentsClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 승인된 결제를 {@code paymentKey}로 전액({@code cancelAmount == null}) 또는 부분 취소하기 위해
     * {@code POST /v1/payments/{paymentKey}/cancel}을 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param paymentKey 취소할 거래의 PG 결제 키(호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 취소 사유 및 금액을 담은 {@link TossPaymentsCancelRequest}
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 취소 반영 결과 {@link TossPaymentsPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentKey}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%B7%A8%EC%86%8C">토스페이먼츠 코어 API - 결제 취소 (POST /v1/payments/{paymentKey}/cancel)</a>
     * @see <a href="https://docs.tosspayments.com/reference/error-codes#%EA%B2%B0%EC%A0%9C-%EC%B7%A8%EC%86%8C">토스페이먼츠 API 에러 코드 - 결제 취소</a>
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
        return TossPaymentsClientSupport.execute("cancel", () -> authenticatedClient.post()
                .uri("/v1/payments/{paymentKey}/cancel", safePaymentKey)
                .headers(headers -> TossPaymentsClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 승인된 결제를 PG 거래 고유 키({@code paymentKey})로 단건 조회하기 위해
     * {@code GET /v1/payments/{paymentKey}}를 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param paymentKey 조회할 결제의 {@code paymentKey}(호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 조회된 거래 상태 {@link TossPaymentsPaymentResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code paymentKey}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#paymentkey%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C">토스페이먼츠 코어 API - paymentKey로 결제 조회 (GET /v1/payments/{paymentKey})</a>
     * @see <a href="https://docs.tosspayments.com/reference/error-codes#%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C">토스페이먼츠 API 에러 코드 - 결제 조회</a>
     */
    public TossPaymentsPaymentResponse getPaymentByPaymentKey(BasicAuth auth, String paymentKey) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safePaymentKey = PathSegmentValidator.requireSafe(paymentKey, "paymentKey");
        return TossPaymentsClientSupport.execute("getPaymentByPaymentKey", () -> authenticatedClient.get()
                .uri("/v1/payments/{paymentKey}", safePaymentKey)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 승인된 결제를 가맹점 주문번호({@code orderId})로 단건 조회하기 위해
     * {@code GET /v1/payments/orders/{orderId}}를 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param orderId 조회할 주문 번호(호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 조회된 거래 상태 {@link TossPaymentsPaymentResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code orderId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#orderid%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C">토스페이먼츠 코어 API - orderId로 결제 조회 (GET /v1/payments/orders/{orderId})</a>
     * @see <a href="https://docs.tosspayments.com/reference/error-codes#%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C">토스페이먼츠 API 에러 코드 - 결제 조회</a>
     */
    public TossPaymentsPaymentResponse getPaymentByOrderId(BasicAuth auth, String orderId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeOrderId = PathSegmentValidator.requireSafe(orderId, "orderId");
        return TossPaymentsClientSupport.execute("getPaymentByOrderId", () -> authenticatedClient.get()
                .uri("/v1/payments/orders/{orderId}", safeOrderId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * HTTP 오류 응답 처리를 {@link TossPaymentsClientSupport#handleErrorResponse}로 위임합니다.
     *
     * @param request 실패한 HTTP 요청
     * @param response 토스페이먼츠 오류 응답
     * @throws IOException 응답 스트림 읽기 중 오류가 발생한 경우
     */
    private void handleError(HttpRequest request, ClientHttpResponse response) throws IOException {
        TossPaymentsClientSupport.handleErrorResponse(objectMapper, request, response);
    }
}
