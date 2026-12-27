package com.nebp.pginterface.v2.provider.omise.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseApiException;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseTransportException;
import com.nebp.pginterface.v2.provider.omise.request.OmiseChargeCaptureRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseChargeCreateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseRefundCreateRequest;
import com.nebp.pginterface.v2.provider.omise.response.OmiseChargeResponse;
import com.nebp.pginterface.v2.provider.omise.response.OmiseRefundResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code omiseRestClient}({@code Omise-Version: 2019-05-29})를 사용해 오미세(Omise)
 * 카드 결제 승인(일회용 토큰·저장 고객 카드·3DS 리다이렉트), 단건 조회, 전액·부분 수동 매입(Capture),
 * 미매입 승인 역거래(Reverse) 및 환불(Refund) 생성·조회 REST API를 1:1로 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>빌링 고객 및 저장 카드 등록·수정·삭제 API는 {@link OmiseCustomerClient}로 분리되어 있으며,
 * 요청마다 전달받은 스토어별 시크릿 키 {@link BasicAuth}({@code skey_...:})와 경로 세그먼트 검증,
 * 마스킹된 예외 변환을 일관되게 수행합니다.
 *
 * @see <a href="https://www.omise.co/charges-api">Omise API Reference - Charges API</a>
 * @see <a href="https://www.omise.co/refunds-api">Omise API Reference - Refunds API</a>
 * @see <a href="https://www.omise.co/api-versioning">Omise API Reference - Versioning (2019-05-29)</a>
 */
@Component
public class OmiseChargeClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 오미세 전용 {@link RestClient}와 오류 본문 역직렬화용 {@link ObjectMapper}를 주입받아
     * 결제·환불 클라이언트를 초기화합니다.
     *
     * @param restClient {@code omiseRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     */
    public OmiseChargeClient(
            @Qualifier("omiseRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 일회용 카드 토큰({@code tokn_...}) 또는 저장된 고객·카드({@code cust_...} / {@code card_...})로
     * 신규 결제를 승인·즉시 매입하기 위해 {@code POST /charges}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보({@code BasicAuth.of("skey_...")})
     * @param request 결제 생성 요청 DTO(오미세 고유 멱등 참조는 {@code ref_id} 필드로 전달)
     * @return 생성된 결제 결과(3DS 필요 시 {@code status = "pending"} 및 {@code authorize_uri} 포함)
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/charges-api">Omise Charges API - Create a charge (POST /charges)</a>
     */
    public OmiseChargeResponse createCharge(BasicAuth auth, OmiseChargeCreateRequest request) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        Objects.requireNonNull(request, "request must not be null");
        return OmiseClientSupport.execute("createCharge", () -> authenticatedClient.post()
                .uri("/charges")
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseChargeResponse.class));
    }

    /**
     * 결제 고유 식별자({@code chargeId})로 최신 거래 상태(3DS 완료 결과·실패 코드·환불 내역 포함)를
     * 단건 조회하기 위해 {@code GET /charges/{id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param chargeId 조회할 결제 식별자(예: {@code chrg_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 조회된 결제 상세 {@link OmiseChargeResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code chargeId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/charges-api">Omise Charges API - Retrieve a charge (GET /charges/{id})</a>
     */
    public OmiseChargeResponse getCharge(BasicAuth auth, String chargeId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeChargeId = PathSegmentValidator.requireSafe(chargeId, "chargeId");
        return OmiseClientSupport.execute("getCharge", () -> authenticatedClient.get()
                .uri("/charges/{id}", safeChargeId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseChargeResponse.class));
    }

    /**
     * 수동 매입 대기({@code capture = false}) 상태인 승인 거래를 승인 금액 전액으로 매입하기 위해
     * 본문 없이 {@code POST /charges/{id}/capture}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param chargeId 매입할 결제 식별자(예: {@code chrg_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 매입 완료된 {@link OmiseChargeResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code chargeId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/charges-api">Omise Charges API - Capture a charge (POST /charges/{id}/capture)</a>
     */
    public OmiseChargeResponse captureCharge(BasicAuth auth, String chargeId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeChargeId = PathSegmentValidator.requireSafe(chargeId, "chargeId");
        return OmiseClientSupport.execute("captureCharge", () -> authenticatedClient.post()
                .uri("/charges/{id}/capture", safeChargeId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseChargeResponse.class));
    }

    /**
     * 사전 승인({@code pre_auth}, {@code capture = false}) 상태인 거래를 지정한 부분 금액
     * ({@code capture_amount})으로 매입하기 위해 {@code POST /charges/{id}/capture}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param chargeId 매입할 결제 식별자(예: {@code chrg_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 부분 매입 금액 등을 담은 {@link OmiseChargeCaptureRequest}
     * @return 부분 매입이 반영된 {@link OmiseChargeResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code chargeId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/charges-api">Omise Charges API - Capture a charge (POST /charges/{id}/capture)</a>
     */
    public OmiseChargeResponse captureCharge(
            BasicAuth auth,
            String chargeId,
            OmiseChargeCaptureRequest request
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeChargeId = PathSegmentValidator.requireSafe(chargeId, "chargeId");
        Objects.requireNonNull(request, "request must not be null");
        return OmiseClientSupport.execute("captureCharge", () -> authenticatedClient.post()
                .uri("/charges/{id}/capture", safeChargeId)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseChargeResponse.class));
    }

    /**
     * 아직 매입되지 않은 승인 거래({@code capture = false})의 승인을 해제(Reverse)하기 위해
     * {@code POST /charges/{id}/reverse}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param chargeId 승인 해제할 결제 식별자(예: {@code chrg_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 승인 역거래 완료 상태({@code reversed = true})가 반영된 {@link OmiseChargeResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code chargeId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/charges-api">Omise Charges API - Reverse a charge (POST /charges/{id}/reverse)</a>
     */
    public OmiseChargeResponse reverseCharge(BasicAuth auth, String chargeId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeChargeId = PathSegmentValidator.requireSafe(chargeId, "chargeId");
        return OmiseClientSupport.execute("reverseCharge", () -> authenticatedClient.post()
                .uri("/charges/{id}/reverse", safeChargeId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseChargeResponse.class));
    }

    /**
     * 매입 완료된 결제({@code chargeId})에 대해 전액 또는 부분 환불을 생성하기 위해
     * {@code POST /charges/{id}/refunds}를 호출합니다(정산 전 전액 환불 시 자동 Void 처리 가능).
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param chargeId 환불할 원거래 결제 식별자(예: {@code chrg_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 환불 금액·사유·{@code ref_id}를 담은 {@link OmiseRefundCreateRequest}
     * @return 생성된 환불 결과 {@link OmiseRefundResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code chargeId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/refunds-api">Omise Refunds API - Create a refund (POST /charges/{id}/refunds)</a>
     */
    public OmiseRefundResponse createRefund(
            BasicAuth auth,
            String chargeId,
            OmiseRefundCreateRequest request
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeChargeId = PathSegmentValidator.requireSafe(chargeId, "chargeId");
        Objects.requireNonNull(request, "request must not be null");
        return OmiseClientSupport.execute("createRefund", () -> authenticatedClient.post()
                .uri("/charges/{id}/refunds", safeChargeId)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseRefundResponse.class));
    }

    /**
     * 특정 결제({@code chargeId})에 속한 개별 환불 건({@code refundId})을 단건 조회하기 위해
     * {@code GET /charges/{id}/refunds/{refund_id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param chargeId 원거래 결제 식별자(예: {@code chrg_...})
     * @param refundId 조회할 환불 식별자(예: {@code rfnd_...})
     * @return 조회된 환불 상세 {@link OmiseRefundResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code chargeId} 또는 {@code refundId}가 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/refunds-api">Omise Refunds API - Retrieve a refund (GET /charges/{id}/refunds/{refund_id})</a>
     */
    public OmiseRefundResponse getRefund(BasicAuth auth, String chargeId, String refundId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeChargeId = PathSegmentValidator.requireSafe(chargeId, "chargeId");
        String safeRefundId = PathSegmentValidator.requireSafe(refundId, "refundId");
        return OmiseClientSupport.execute("getRefund", () -> authenticatedClient.get()
                .uri("/charges/{id}/refunds/{refund_id}", safeChargeId, safeRefundId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseRefundResponse.class));
    }
}
