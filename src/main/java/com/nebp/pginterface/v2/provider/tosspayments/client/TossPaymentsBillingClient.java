package com.nebp.pginterface.v2.provider.tosspayments.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsTransportException;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsBillingDeleteResponse;
import com.nebp.pginterface.v2.provider.tosspayments.response.TossPaymentsBillingIssueResponse;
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
 * 격리 구성된 {@code tossPaymentsRestClient}를 사용해 토스페이먼츠 빌링키 발급, 자동결제 승인 및
 * 빌링키 삭제 REST API를 1:1로 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>일반결제 승인·결제 취소·단건 조회 API는 {@link TossPaymentsPaymentClient}로 분리되어 있으며,
 * {@code /v1/billing/{billingKey}} 경로의 평문 빌링키는 로그 및 전송 예외 전반에서
 * {@code /v1/billing/[MASKED]}로 일관 마스킹됩니다.
 *
 * @see <a href="https://docs.tosspayments.com/reference">토스페이먼츠 개발자센터 - 코어 API 레퍼런스</a>
 * @see <a href="https://docs.tosspayments.com/guides/v2/billing/integration">토스페이먼츠 개발자센터 - 자동결제(빌링) 연동 가이드</a>
 * @see <a href="https://docs.tosspayments.com/reference/error-codes">토스페이먼츠 개발자센터 - API 에러 코드</a>
 */
@Component
public class TossPaymentsBillingClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 토스페이먼츠 전용 {@link RestClient}와 JSON 오류 역직렬화용 {@link ObjectMapper}를 주입받아
     * 빌링 클라이언트를 초기화합니다.
     *
     * @param restClient {@code tossPaymentsRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     * @see <a href="https://docs.tosspayments.com/reference/using-api/authorization#%EC%8B%9C%ED%81%AC%EB%A6%BF-%ED%82%A4%EB%A1%9C-%EC%9D%B8%EC%A6%9D%ED%95%98%EA%B8%B0">토스페이먼츠 개발자센터 - 시크릿 키로 인증하기</a>
     */
    public TossPaymentsBillingClient(
            @Qualifier("tossPaymentsRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 자동결제 등록창 인증 후 전달받은 일회성 {@code authKey}와 {@code customerKey}로
     * 빌링키({@code Billing} 객체)를 발급받기 위해 {@code POST /v1/billing/authorizations/issue}를 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param request 빌링키 발급 요청 DTO
     * @return 발급된 빌링키 및 결제수단 상세 {@link TossPaymentsBillingIssueResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#%EC%9D%B8%EC%A6%95-%EC%A0%95%EB%B3%B4authkey%EB%A1%9C-%EB%B9%8C%EB%A7%81%ED%82%A4-%EB%B0%9C%EA%B8%89">토스페이먼츠 코어 API - 인증 정보(authKey)로 빌링키 발급 (POST /v1/billing/authorizations/issue)</a>
     * @see <a href="https://docs.tosspayments.com/reference/error-codes#%EC%B9%B4%EB%93%9C-%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EB%B9%8C%EB%A7%81%ED%82%A4-%EB%B0%9C%EA%B8%89-%EC%9A%94%EC%B2%AD">토스페이먼츠 API 에러 코드 - 카드 자동결제 빌링키 발급 요청</a>
     */
    public TossPaymentsBillingIssueResponse issueBillingKey(
            BasicAuth auth,
            TossPaymentsBillingIssueRequest request
    ) {
        return issueBillingKey(auth, request, null);
    }

    /**
     * 선택적 {@code Idempotency-Key} 헤더와 함께 일회성 {@code authKey}와 {@code customerKey}로
     * 빌링키({@code Billing} 객체)를 발급받기 위해 {@code POST /v1/billing/authorizations/issue}를 호출합니다.
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param request 빌링키 발급 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 발급된 빌링키 및 결제수단 상세 {@link TossPaymentsBillingIssueResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#%EC%9D%B8%EC%A6%9D-%EC%A0%95%EB%B3%B4authkey%EB%A1%9C-%EB%B9%8C%EB%A7%81%ED%82%A4-%EB%B0%9C%EA%B8%89">토스페이먼츠 코어 API - 인증 정보(authKey)로 빌링키 발급 (POST /v1/billing/authorizations/issue)</a>
     * @see <a href="https://docs.tosspayments.com/reference/using-api/authorization#%EB%A9%B1%EB%93%B1%ED%82%A4-%EC%82%AC%EC%9A%A9%ED%95%98%EA%B8%B0">토스페이먼츠 개발자센터 - 멱등키 사용하기 (Idempotency-Key)</a>
     */
    public TossPaymentsBillingIssueResponse issueBillingKey(
            BasicAuth auth,
            TossPaymentsBillingIssueRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        Objects.requireNonNull(request, "request must not be null");
        return TossPaymentsClientSupport.execute("issueBillingKey", () -> authenticatedClient.post()
                .uri("/v1/billing/authorizations/issue")
                .headers(headers -> TossPaymentsClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(TossPaymentsBillingIssueResponse.class));
    }

    /**
     * 발급된 {@code billingKey}와 매핑된 {@code customerKey} 및 주문 정보로 자동결제를 승인하기 위해
     * {@code POST /v1/billing/{billingKey}}를 호출합니다(로그·전송 예외에서 {@code /v1/billing/[MASKED]}로 마스킹).
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param billingKey 평문 빌링키(호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 빌링 결제 요청 DTO
     * @param idempotencyKey 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 결제 승인 결과 {@link TossPaymentsPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code billingKey}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8">토스페이먼츠 코어 API - 자동결제 승인 (POST /v1/billing/{billingKey})</a>
     * @see <a href="https://docs.tosspayments.com/reference/error-codes#%EC%B9%B4%EB%93%9C-%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8">토스페이먼츠 API 에러 코드 - 카드 자동결제 승인</a>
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
        return TossPaymentsClientSupport.execute("chargeBilling", () -> authenticatedClient.post()
                .uri("/v1/billing/{billingKey}", safeBillingKey)
                .headers(headers -> TossPaymentsClientSupport.applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(TossPaymentsPaymentResponse.class));
    }

    /**
     * 더 이상 사용하지 않는 발급 빌링키를 폐기하기 위해 {@code DELETE /v1/billing/{billingKey}}를 호출합니다
     * (로그·전송 예외에서 {@code /v1/billing/[MASKED]}로 마스킹).
     *
     * @param auth 스토어별 토스페이먼츠 HTTP Basic 인증 정보
     * @param billingKey 삭제할 평문 빌링키(호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 삭제 완료 응답 {@link TossPaymentsBillingDeleteResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code billingKey}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws TossPaymentsApiException 토스페이먼츠가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws TossPaymentsTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.tosspayments.com/reference#%EB%B9%8C%EB%A7%81%ED%82%A4-%EC%82%AD%EC%A0%9C">토스페이먼츠 코어 API - 빌링키 삭제 (DELETE /v1/billing/{billingKey})</a>
     * @see <a href="https://docs.tosspayments.com/guides/v2/billing/integration">토스페이먼츠 개발자센터 - 자동결제(빌링) 연동 가이드</a>
     */
    public TossPaymentsBillingDeleteResponse deleteBillingKey(BasicAuth auth, String billingKey) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeBillingKey = PathSegmentValidator.requireSafe(billingKey, "billingKey");
        return TossPaymentsClientSupport.execute("deleteBillingKey", () -> authenticatedClient.delete()
                .uri("/v1/billing/{billingKey}", safeBillingKey)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleError)
                .body(TossPaymentsBillingDeleteResponse.class));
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
