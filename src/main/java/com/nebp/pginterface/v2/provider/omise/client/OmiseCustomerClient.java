package com.nebp.pginterface.v2.provider.omise.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseApiException;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseTransportException;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCardUpdateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCustomerCreateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCustomerUpdateRequest;
import com.nebp.pginterface.v2.provider.omise.response.OmiseCardResponse;
import com.nebp.pginterface.v2.provider.omise.response.OmiseCustomerResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code omiseRestClient}({@code Omise-Version: 2019-05-29})를 사용해 오미세(Omise)
 * 빌링 고객 생성·조회·수정(카드 추가·기본 카드 변경)·삭제 및 저장 카드 단건 조회·수정·삭제 REST API를
 * 1:1로 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>카드 결제 승인·매입·역거래·환불 API는 {@link OmiseChargeClient}로 분리되어 있으며,
 * 요청마다 전달받은 스토어별 시크릿 키 {@link BasicAuth}({@code skey_...:})와 경로 세그먼트 검증,
 * 마스킹된 예외 변환을 일관되게 수행합니다.
 *
 * @see <a href="https://www.omise.co/customers-api">Omise API Reference - Customers API</a>
 * @see <a href="https://www.omise.co/cards-api">Omise API Reference - Cards API</a>
 */
@Component
public class OmiseCustomerClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /**
     * 오미세 전용 {@link RestClient}와 오류 본문 역직렬화용 {@link ObjectMapper}를 주입받아
     * 고객·저장 카드 클라이언트를 초기화합니다.
     *
     * @param restClient {@code omiseRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     */
    public OmiseCustomerClient(
            @Qualifier("omiseRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 신규 빌링 고객을 생성(선택적으로 일회용 토큰 {@code card = "tokn_..."}를 최초 저장 카드로 등록)하기 위해
     * {@code POST /customers}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param request 고객 생성 요청 DTO
     * @return 생성된 고객 및 저장 카드 목록을 담은 {@link OmiseCustomerResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/customers-api">Omise Customers API - Create a customer (POST /customers)</a>
     */
    public OmiseCustomerResponse createCustomer(BasicAuth auth, OmiseCustomerCreateRequest request) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        Objects.requireNonNull(request, "request must not be null");
        return OmiseClientSupport.execute("createCustomer", () -> authenticatedClient.post()
                .uri("/customers")
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseCustomerResponse.class));
    }

    /**
     * 고객 고유 식별자({@code customerId})로 빌링 고객 정보와 등록된 저장 카드 목록을 조회하기 위해
     * {@code GET /customers/{id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param customerId 조회할 고객 식별자(예: {@code cust_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 조회된 고객 상세 {@link OmiseCustomerResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code customerId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/customers-api">Omise Customers API - Retrieve a customer (GET /customers/{id})</a>
     */
    public OmiseCustomerResponse getCustomer(BasicAuth auth, String customerId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeCustomerId = PathSegmentValidator.requireSafe(customerId, "customerId");
        return OmiseClientSupport.execute("getCustomer", () -> authenticatedClient.get()
                .uri("/customers/{id}", safeCustomerId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseCustomerResponse.class));
    }

    /**
     * 기존 고객({@code customerId})에게 새 카드 토큰({@code tokn_...})을 추가하거나 기본 카드
     * ({@code default_card})·이메일·설명을 갱신하기 위해 {@code PATCH /customers/{id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param customerId 수정할 고객 식별자(예: {@code cust_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @param request 고객 수정 요청 DTO
     * @return 갱신된 고객 상세 {@link OmiseCustomerResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code customerId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/customers-api">Omise Customers API - Update a customer (PATCH /customers/{id})</a>
     */
    public OmiseCustomerResponse updateCustomer(
            BasicAuth auth,
            String customerId,
            OmiseCustomerUpdateRequest request
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeCustomerId = PathSegmentValidator.requireSafe(customerId, "customerId");
        Objects.requireNonNull(request, "request must not be null");
        return OmiseClientSupport.execute("updateCustomer", () -> authenticatedClient.patch()
                .uri("/customers/{id}", safeCustomerId)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseCustomerResponse.class));
    }

    /**
     * 빌링 고객 리소스({@code customerId})를 삭제하기 위해 {@code DELETE /customers/{id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param customerId 삭제할 고객 식별자(예: {@code cust_...}, 호출 전 경로 세그먼트 안전성 검증 수행)
     * @return 삭제 완료({@code deleted = true}) 상태가 담긴 {@link OmiseCustomerResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code customerId}가 비어 있거나 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/customers-api">Omise Customers API - Destroy a customer (DELETE /customers/{id})</a>
     */
    public OmiseCustomerResponse deleteCustomer(BasicAuth auth, String customerId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeCustomerId = PathSegmentValidator.requireSafe(customerId, "customerId");
        return OmiseClientSupport.execute("deleteCustomer", () -> authenticatedClient.delete()
                .uri("/customers/{id}", safeCustomerId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseCustomerResponse.class));
    }

    /**
     * 고객({@code customerId})에게 등록된 특정 저장 카드({@code cardId})를 단건 조회하기 위해
     * {@code GET /customers/{id}/cards/{card_id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param customerId 고객 식별자(예: {@code cust_...})
     * @param cardId 조회할 카드 식별자(예: {@code card_...})
     * @return 조회된 저장 카드 상세 {@link OmiseCardResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code customerId} 또는 {@code cardId}가 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/cards-api">Omise Cards API - Retrieve a card (GET /customers/{id}/cards/{card_id})</a>
     */
    public OmiseCardResponse getCard(BasicAuth auth, String customerId, String cardId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeCustomerId = PathSegmentValidator.requireSafe(customerId, "customerId");
        String safeCardId = PathSegmentValidator.requireSafe(cardId, "cardId");
        return OmiseClientSupport.execute("getCard", () -> authenticatedClient.get()
                .uri("/customers/{id}/cards/{card_id}", safeCustomerId, safeCardId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseCardResponse.class));
    }

    /**
     * 고객({@code customerId})에게 등록된 저장 카드({@code cardId})의 만료일·소유자명·청구지 정보를 갱신하기 위해
     * {@code PATCH /customers/{id}/cards/{card_id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param customerId 고객 식별자(예: {@code cust_...})
     * @param cardId 수정할 카드 식별자(예: {@code card_...})
     * @param request 카드 수정 요청 DTO
     * @return 수정된 저장 카드 상세 {@link OmiseCardResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code customerId} 또는 {@code cardId}가 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/cards-api">Omise Cards API - Update a card (PATCH /customers/{id}/cards/{card_id})</a>
     */
    public OmiseCardResponse updateCard(
            BasicAuth auth,
            String customerId,
            String cardId,
            OmiseCardUpdateRequest request
    ) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeCustomerId = PathSegmentValidator.requireSafe(customerId, "customerId");
        String safeCardId = PathSegmentValidator.requireSafe(cardId, "cardId");
        Objects.requireNonNull(request, "request must not be null");
        return OmiseClientSupport.execute("updateCard", () -> authenticatedClient.patch()
                .uri("/customers/{id}/cards/{card_id}", safeCustomerId, safeCardId)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseCardResponse.class));
    }

    /**
     * 고객({@code customerId})에게 등록된 특정 저장 카드({@code cardId})를 삭제하기 위해
     * {@code DELETE /customers/{id}/cards/{card_id}}를 호출합니다.
     *
     * @param auth 스토어별 오미세 시크릿 키 Basic 인증 정보
     * @param customerId 고객 식별자(예: {@code cust_...})
     * @param cardId 삭제할 카드 식별자(예: {@code card_...})
     * @return 삭제 완료({@code deleted = true}) 상태가 담긴 {@link OmiseCardResponse}
     * @throws NullPointerException {@code auth}가 {@code null}인 경우
     * @throws IllegalArgumentException {@code customerId} 또는 {@code cardId}가 안전하지 않은 경로 문자를 포함한 경우
     * @throws OmiseApiException 오미세가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws OmiseTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://www.omise.co/cards-api">Omise Cards API - Destroy a card (DELETE /customers/{id}/cards/{card_id})</a>
     */
    public OmiseCardResponse deleteCard(BasicAuth auth, String customerId, String cardId) {
        RestClient authenticatedClient = RestClientFactory.withBasicAuth(restClient, auth);
        String safeCustomerId = PathSegmentValidator.requireSafe(customerId, "customerId");
        String safeCardId = PathSegmentValidator.requireSafe(cardId, "cardId");
        return OmiseClientSupport.execute("deleteCard", () -> authenticatedClient.delete()
                .uri("/customers/{id}/cards/{card_id}", safeCustomerId, safeCardId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, OmiseClientSupport.errorHandler(objectMapper))
                .body(OmiseCardResponse.class));
    }
}
