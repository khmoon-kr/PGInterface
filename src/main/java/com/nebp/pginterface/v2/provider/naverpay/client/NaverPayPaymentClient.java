package com.nebp.pginterface.v2.provider.naverpay.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayProperties;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayApiException;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayTransportException;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayApplyRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayCancelRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayCashReceiptRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayHistoryQueryRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayPurchaseConfirmRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayApplyResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayCancelResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayCashReceiptResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayHistoryResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayPurchaseConfirmResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayReserveResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code naverPayRestClient}를 사용해 네이버페이(Naver Pay) 온라인 단건결제 예약(v2),
 * 결제 승인(v2.2), 단건·자동 공통 결제 취소(v1), 결제 내역 단건·기간 조회(v2.3), 현금영수증 금액 조회(v2) 및
 * 거래 완료(구매확정, v1) API를 1:1로 호출하는 클라이언트입니다.
 *
 * <p>운영({@code https://pay.paygate.naver.com})과 개발/샌드박스({@code https://dev-pay.paygate.naver.com})
 * 엔드포인트를 {@link #forEnvironment(EndpointEnvironment)}, {@link #forPartner(String, EndpointEnvironment)},
 * {@link #withBaseUrl(String)}로 하부 커넥션 풀을 공유하며 요청 단위로 전환할 수 있습니다.
 *
 * @see <a href="https://docs.pay.naver.com/docs/onetime-payment/onetime-payment-overview">네이버페이 개발자문서 - 단건결제 개요</a>
 * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
 */
@Component
public class NaverPayPaymentClient {

    private final RestClient restClient;
    private final NaverPayProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;
    private final String partnerPrefix;

    /**
     * 네이버페이 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아 단건결제 클라이언트를 초기화합니다.
     *
     * @param restClient {@code naverPayRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 네이버페이 운영·샌드박스 URL, 파트너 접두사 및 타임아웃 프로퍼티
     * @param objectMapper 응답 및 오류 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public NaverPayPaymentClient(
            @Qualifier("naverPayRestClient") RestClient restClient,
            NaverPayProperties properties,
            ObjectMapper objectMapper
    ) {
        this(restClient, properties, objectMapper, null, properties.partnerPrefix());
    }

    /**
     * 대상 {@code baseUrlOverride}와 {@code partnerPrefix}가 바인딩된 불변 클라이언트 뷰를 생성합니다.
     *
     * @param restClient 기반 {@link RestClient}
     * @param properties 네이버페이 프로퍼티
     * @param objectMapper JSON 매퍼
     * @param baseUrlOverride 검증된 Base URL 오버라이드({@code null}이면 기본 URL 사용)
     * @param partnerPrefix 검증된 첫 경로 세그먼트 파트너 접두사
     */
    private NaverPayPaymentClient(
            RestClient restClient,
            NaverPayProperties properties,
            ObjectMapper objectMapper,
            String baseUrlOverride,
            String partnerPrefix
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
        this.baseUrlOverride = baseUrlOverride;
        this.partnerPrefix = PathSegmentValidator.requireSafe(partnerPrefix, "partnerPrefix");
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 지정한 {@link EndpointEnvironment}(운영 {@code LIVE} 또는
     * 개발/샌드박스 {@code SANDBOX}) 엔드포인트로 호출하는 불변 클라이언트 뷰를 반환합니다.
     *
     * @param environment 호출할 대상 엔드포인트 환경
     * @return 대상 환경 URL이 바인딩된 {@link NaverPayPaymentClient} 뷰
     * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
     */
    public NaverPayPaymentClient forEnvironment(EndpointEnvironment environment) {
        return new NaverPayPaymentClient(
                restClient, properties, objectMapper, properties.resolveBaseUrl(environment), partnerPrefix);
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 파트너 경로 접두사와 {@link EndpointEnvironment}를
     * 함께 지정한 불변 클라이언트 뷰를 반환합니다.
     *
     * @param partnerPrefix 첫 경로 세그먼트 파트너 접두사
     * @param environment 호출할 대상 엔드포인트 환경
     * @return 파트너 경로와 환경이 바인딩된 {@link NaverPayPaymentClient} 뷰
     * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
     */
    public NaverPayPaymentClient forPartner(String partnerPrefix, EndpointEnvironment environment) {
        return new NaverPayPaymentClient(
                restClient, properties, objectMapper, properties.resolveBaseUrl(environment), partnerPrefix);
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 네이버페이 Base URL로 호출하는 불변 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 네이버페이 공식 HTTPS 도메인 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link NaverPayPaymentClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
     */
    public NaverPayPaymentClient withBaseUrl(String baseUrlOverride) {
        String validated = NaverPayClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new NaverPayPaymentClient(restClient, properties, objectMapper, validated, partnerPrefix);
    }

    /**
     * Non-SDK 방식의 단건결제 예약을 수행하기 위해 {@code POST /{partner}/naverpay/payments/v2/reserve}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 인증 정보({@code NaverPayAuth.of(...)})
     * @param request 단건결제 예약 JSON 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 발급된 {@code reserveId}를 포함한 {@link NaverPayReserveResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/more-information/non-sdk-integration/onetime-payment-reserve">네이버페이 개발자문서 - 단건결제 예약</a>
     */
    public NaverPayReserveResponse reservePayment(
            HttpAuth auth, NaverPayReserveRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "reservePayment",
                request, idempotencyKey, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayReserveResponse.class, "/{partner}/naverpay/payments/v2/reserve", partnerPrefix);
    }

    /**
     * 결제 인증 후 발급된 {@code paymentId}로 단건 결제를 최종 승인 확정하기 위해
     * {@code POST /{partner}/naverpay/payments/v2.2/apply/payment}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 인증 정보
     * @param request 단건 결제 승인 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 결제 승인 결과 상세를 포함한 {@link NaverPayApplyResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/onetime-payment/payment/apply">네이버페이 개발자문서 - 단건 결제 승인 (v2.2)</a>
     */
    public NaverPayApplyResponse applyPayment(
            HttpAuth auth, NaverPayApplyRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "applyPayment",
                NaverPayFormEncoder.encodeApply(request), idempotencyKey, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayApplyResponse.class, "/{partner}/naverpay/payments/v2.2/apply/payment", partnerPrefix);
    }

    /**
     * 단건결제 및 자동결제로 승인된 거래를 전액 또는 부분 취소하기 위해
     * {@code POST /{partner}/naverpay/payments/v1/cancel}을 호출합니다.
     *
     * @param auth 스토어별 네이버페이 인증 정보
     * @param request 결제 취소 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 취소 결과({@code Success} 또는 {@code CancelNotComplete})를 담은 {@link NaverPayCancelResponse}
     * @throws NaverPayApiException HTTP 오류 또는 취소 거절 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/onetime-payment/payment/cancel">네이버페이 개발자문서 - 단건·자동 결제 취소 (v1)</a>
     */
    public NaverPayCancelResponse cancelPayment(
            HttpAuth auth, NaverPayCancelRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "cancelPayment",
                NaverPayFormEncoder.encodeCancel(request), idempotencyKey,
                NaverPayClientSupport.SUCCESS_OR_CANCEL_NOT_COMPLETE,
                NaverPayCancelResponse.class, "/{partner}/naverpay/payments/v1/cancel", partnerPrefix);
    }

    /**
     * 특정 네이버페이 결제번호({@code paymentId})의 승인·취소 이력을 조회하기 위해
     * {@code POST /{partner}/naverpay/payments/v2.3/list/history/{paymentId}}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 인증 정보
     * @param paymentId 조회할 네이버페이 결제번호(경로 세그먼트 검증 수행)
     * @param request 페이징·승인유형 필터 요청 DTO
     * @return 결제번호별 승인·취소 내역 목록을 담은 {@link NaverPayHistoryResponse}
     * @throws NaverPayApiException HTTP 오류 또는 조회 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/onetime-payment/additional/payments_history">네이버페이 개발자문서 - 결제 내역 조회 (v2.3)</a>
     */
    public NaverPayHistoryResponse getPaymentHistoryById(
            HttpAuth auth, String paymentId, NaverPayHistoryQueryRequest request) {
        Objects.requireNonNull(auth, "auth must not be null");
        String safePaymentId = PathSegmentValidator.requireSafe(paymentId, "paymentId");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "getPaymentHistoryById",
                request, null, NaverPayClientSupport.SUCCESS_ONLY, NaverPayHistoryResponse.class,
                "/{partner}/naverpay/payments/v2.3/list/history/{paymentId}", partnerPrefix, safePaymentId);
    }

    /**
     * 기간(최대 31일) 기준으로 결제·취소 내역을 페이징 조회하기 위해
     * {@code POST /{partner}/naverpay/payments/v2.3/list/history}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 인증 정보
     * @param request 검색 시작·종료 일시 및 페이징 조건을 담은 요청 DTO
     * @return 기간별 결제 내역 목록을 담은 {@link NaverPayHistoryResponse}
     * @throws NaverPayApiException HTTP 오류 또는 조회 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/onetime-payment/additional/payments_history">네이버페이 개발자문서 - 결제 내역 조회 (v2.3)</a>
     */
    public NaverPayHistoryResponse listPaymentHistory(HttpAuth auth, NaverPayHistoryQueryRequest request) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "listPaymentHistory",
                request, null, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayHistoryResponse.class, "/{partner}/naverpay/payments/v2.3/list/history", partnerPrefix);
    }

    /**
     * 최대 100개 결제번호에 대한 현금영수증 발행 대상 금액을 일괄 조회하기 위해
     * {@code POST /{partner}/naverpay/payments/v2/receipt/cash-amount}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 인증 정보
     * @param request 조회 대상 {@code paymentIds} 목록을 담은 요청 DTO
     * @return 결제번호별 현금영수증 발행 대상 금액 목록을 담은 {@link NaverPayCashReceiptResponse}
     * @throws NaverPayApiException HTTP 오류 또는 조회 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/onetime-payment/additional/cash-receipt">네이버페이 개발자문서 - 현금영수증 금액 조회 (v2)</a>
     */
    public NaverPayCashReceiptResponse getCashReceiptAmount(HttpAuth auth, NaverPayCashReceiptRequest request) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "getCashReceiptAmount",
                request, null, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayCashReceiptResponse.class, "/{partner}/naverpay/payments/v2/receipt/cash-amount", partnerPrefix);
    }

    /**
     * 거래 완료일(구매확정일) 기준 정산 가맹점에서 거래 완료를 확정하기 위해
     * {@code POST /{partner}/naverpay/payments/v1/purchase-confirm}을 호출합니다.
     *
     * @param auth 스토어별 네이버페이 인증 정보
     * @param request 거래 완료 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 구매 확정 일시를 담은 {@link NaverPayPurchaseConfirmResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/onetime-payment/additional/purchase-confirm">네이버페이 개발자문서 - 거래 완료 (v1)</a>
     */
    public NaverPayPurchaseConfirmResponse confirmPurchase(
            HttpAuth auth, NaverPayPurchaseConfirmRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "confirmPurchase",
                NaverPayFormEncoder.encodePurchaseConfirm(request), idempotencyKey, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayPurchaseConfirmResponse.class, "/{partner}/naverpay/payments/v1/purchase-confirm", partnerPrefix);
    }
}
