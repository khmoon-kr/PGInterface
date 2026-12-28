package com.nebp.pginterface.v2.provider.worldpayaccess.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessTransportException;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessCancelRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessIncrementalAuthRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialCancelRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialRefundRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialSettleRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessManagementResponse;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessPaymentResponse;
import com.nebp.pginterface.v2.provider.worldpayaccess.response.WorldpayAccessQueryResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 월드페이 엑세스(Worldpay Access) Payments API({@code WP-Api-Version: 2024-06-01}) 응답에서
 * 반환된 HATEOAS 링크({@code _links.self.href} 및 {@code _actions.*.href})를 검증해
 * 결제 상태 조회, 매입(전액·부분), 승인 취소(전액·부분), 환불(전액·부분), 역거래 및 증액 승인을
 * 1:1로 호출하는 사후관리 클라이언트 컴포넌트입니다.
 *
 * <p>운영({@code https://access.worldpay.com})과 샌드박스({@code https://try.access.worldpay.com})의
 * HATEOAS 링크 Origin 및 상대 경로 기준을 {@link #forEnvironment(EndpointEnvironment)}로 전환할 수 있으며,
 * {@link ActionUriValidator}로 허용 Origin·도메인을 검증한 뒤 {@code RestClient.uri(URI)}로 호출합니다.
 *
 * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments">Worldpay Access - Manage Payments API (2024-06-01)</a>
 * @see <a href="https://docs.worldpay.com/access/products/reference/api-principles">Worldpay Access - API Principles (HATEOAS Links and Actions)</a>
 */
@Component
public class WorldpayAccessManagementClient {

    private final RestClient restClient;
    private final WorldpayAccessProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 월드페이 엑세스 전용 {@link RestClient}, 연결 설정 프로퍼티 및 오류 역직렬화용 {@link ObjectMapper}를
     * 주입받아 사후관리 클라이언트를 초기화합니다.
     *
     * @param restClient {@code worldpayAccessRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 월드페이 엑세스 운영·샌드박스 URL·버전 프로퍼티
     * @param objectMapper 오류 본문 파싱용 {@link ObjectMapper}
     */
    public WorldpayAccessManagementClient(
            @Qualifier("worldpayAccessRestClient") RestClient restClient,
            WorldpayAccessProperties properties,
            ObjectMapper objectMapper
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 지정한 {@link EndpointEnvironment}(운영 {@code LIVE} 또는
     * 샌드박스 {@code SANDBOX}) 기준 URL이 바인딩된 불변 사후관리 클라이언트 뷰를 반환합니다.
     *
     * @param environment 호출할 대상 엔드포인트 환경
     * @return 대상 환경이 적용된 {@link WorldpayAccessManagementClient} 뷰
     * @see <a href="https://docs.worldpay.com/access/products/reference/api-principles">Worldpay Access - Environments (Try &amp; Live)</a>
     */
    public WorldpayAccessManagementClient forEnvironment(EndpointEnvironment environment) {
        return new WorldpayAccessManagementClient(
                restClient,
                properties.withEnvironment(environment),
                objectMapper
        );
    }

    /**
     * 결제 응답의 {@code _links.self.href} HATEOAS 링크로 {@code GET} 요청을 보내 현재 결제 상태를 조회합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param selfHref 결제 응답에서 수신한 {@code _links.self.href} 원문 URL
     * @return 조회된 결제 상태 {@link WorldpayAccessQueryResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments">Worldpay Access - Payment Query Request</a>
     */
    public WorldpayAccessQueryResponse queryPayment(BasicAuth auth, String selfHref) {
        return WorldpayAccessClientSupport.getAction(
                restClient, auth, selfHref, properties.activeBaseUrl(), properties,
                "selfHref", "queryPayment", objectMapper, WorldpayAccessQueryResponse.class
        );
    }

    /**
     * 승인된 결제의 전액 매입을 위해 {@code _actions.settlePayment.href} 링크를 {@code POST}로 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param settleHref {@code _actions.settlePayment.href} 원문 URL
     * @return 매입 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments/settle">Worldpay Access - Settle Payment</a>
     */
    public WorldpayAccessManagementResponse settle(BasicAuth auth, String settleHref) {
        return WorldpayAccessClientSupport.postEmptyAction(
                restClient, auth, settleHref, properties.activeBaseUrl(), properties,
                "settleHref", "settle", objectMapper, WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 승인된 결제의 일부 금액만 부분 매입하기 위해 {@code _actions.partiallySettlePayment.href}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param partialSettleHref {@code _actions.partiallySettlePayment.href} 원문 URL
     * @param request 부분 매입 금액·통화·참조번호·시퀀스 요청 DTO
     * @return 부분 매입 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments">Worldpay Access - Partial Settle</a>
     */
    public WorldpayAccessManagementResponse partialSettle(
            BasicAuth auth,
            String partialSettleHref,
            WorldpayAccessPartialSettleRequest request
    ) {
        return WorldpayAccessClientSupport.postJsonAction(
                restClient, auth, partialSettleHref, properties.activeBaseUrl(), properties,
                "partialSettleHref", request, "partialSettle", objectMapper,
                WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 매입 전 승인 결제를 전액 승인 취소하기 위해 {@code _actions.cancelPayment.href}를 본문 없이 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param cancelHref {@code _actions.cancelPayment.href} 원문 URL
     * @return 승인 취소 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments/cancel">Worldpay Access - Cancel Payment</a>
     */
    public WorldpayAccessManagementResponse cancel(BasicAuth auth, String cancelHref) {
        return WorldpayAccessClientSupport.postEmptyAction(
                restClient, auth, cancelHref, properties.activeBaseUrl(), properties,
                "cancelHref", "cancel", objectMapper, WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 매입 전 승인 결제를 취소 참조 번호와 함께 전액 취소하기 위해 {@code _actions.cancelPayment.href}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param cancelHref {@code _actions.cancelPayment.href} 원문 URL
     * @param request 취소 참조 번호를 담은 요청 DTO
     * @return 승인 취소 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments/cancel">Worldpay Access - Cancel Payment</a>
     */
    public WorldpayAccessManagementResponse cancel(
            BasicAuth auth,
            String cancelHref,
            WorldpayAccessCancelRequest request
    ) {
        return WorldpayAccessClientSupport.postJsonAction(
                restClient, auth, cancelHref, properties.activeBaseUrl(), properties,
                "cancelHref", request, "cancel", objectMapper,
                WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 매입 전 승인 결제의 일부 금액을 부분 승인 취소하기 위해 {@code _actions.partiallyCancelPayment.href}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param partialCancelHref {@code _actions.partiallyCancelPayment.href} 원문 URL
     * @param request 부분 취소 금액·통화·참조번호 요청 DTO
     * @return 부분 취소 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments">Worldpay Access - Partial Cancel</a>
     */
    public WorldpayAccessManagementResponse partialCancel(
            BasicAuth auth,
            String partialCancelHref,
            WorldpayAccessPartialCancelRequest request
    ) {
        return WorldpayAccessClientSupport.postJsonAction(
                restClient, auth, partialCancelHref, properties.activeBaseUrl(), properties,
                "partialCancelHref", request, "partialCancel", objectMapper,
                WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 매입 완료 결제의 전액 환불을 위해 {@code _actions.refundPayment.href}를 본문 없이 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param refundHref {@code _actions.refundPayment.href} 원문 URL
     * @return 환불 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments">Worldpay Access - Refund Payment</a>
     */
    public WorldpayAccessManagementResponse refund(BasicAuth auth, String refundHref) {
        return WorldpayAccessClientSupport.postEmptyAction(
                restClient, auth, refundHref, properties.activeBaseUrl(), properties,
                "refundHref", "refund", objectMapper, WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 매입 완료 결제의 일부 금액을 부분 환불하기 위해 {@code _actions.partiallyRefundPayment.href}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param partialRefundHref {@code _actions.partiallyRefundPayment.href} 원문 URL
     * @param request 부분 환불 금액·통화·참조번호 요청 DTO
     * @return 부분 환불 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments/partialrefund">Worldpay Access - Partial Refund</a>
     */
    public WorldpayAccessManagementResponse partialRefund(
            BasicAuth auth,
            String partialRefundHref,
            WorldpayAccessPartialRefundRequest request
    ) {
        return WorldpayAccessClientSupport.postJsonAction(
                restClient, auth, partialRefundHref, properties.activeBaseUrl(), properties,
                "partialRefundHref", request, "partialRefund", objectMapper,
                WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 역거래(Reversal)를 요청하기 위해 {@code _actions.reversePayment.href}를 본문 없이 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param reverseHref {@code _actions.reversePayment.href} 원문 URL
     * @return 역거래 접수 결과 {@link WorldpayAccessManagementResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments">Worldpay Access - Reverse Payment</a>
     */
    public WorldpayAccessManagementResponse reverse(BasicAuth auth, String reverseHref) {
        return WorldpayAccessClientSupport.postEmptyAction(
                restClient, auth, reverseHref, properties.activeBaseUrl(), properties,
                "reverseHref", "reverse", objectMapper, WorldpayAccessManagementResponse.class
        );
    }

    /**
     * 추정 승인 결제의 승인 한도를 증액하기 위해 {@code _actions.increaseAuthorizedAmount.href}를 호출합니다.
     *
     * @param auth 스토어별 월드페이 엑세스 HTTP Basic 인증 정보
     * @param incrementalAuthHref {@code _actions.increaseAuthorizedAmount.href} 원문 URL
     * @param request 증액할 금액 및 통화 요청 DTO
     * @return 증액 승인 결과 {@link WorldpayAccessPaymentResponse}
     * @throws WorldpayAccessApiException 월드페이가 HTTP {@code 4xx}/{@code 5xx} 오류를 반환한 경우
     * @throws WorldpayAccessTransportException 타임아웃·네트워크 장애로 응답을 받지 못한 경우
     * @see <a href="https://docs.worldpay.com/access/products/payments/openapi/manage-payments">Worldpay Access - Incremental Authorization</a>
     */
    public WorldpayAccessPaymentResponse incrementalAuthorize(
            BasicAuth auth,
            String incrementalAuthHref,
            WorldpayAccessIncrementalAuthRequest request
    ) {
        return WorldpayAccessClientSupport.postJsonAction(
                restClient, auth, incrementalAuthHref, properties.activeBaseUrl(), properties,
                "incrementalAuthHref", request, "incrementalAuthorize", objectMapper,
                WorldpayAccessPaymentResponse.class
        );
    }
}
