package com.nebp.pginterface.v2.provider.naverpay.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.support.PathSegmentValidator;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayProperties;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayApiException;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayTransportException;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentExpireRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentListRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayApplyResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentExpireResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentListResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentPayReserveResponse;
import com.nebp.pginterface.v2.provider.naverpay.response.NaverPayRecurrentRegistResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code naverPayRestClient}를 사용해 네이버페이(Naver Pay) 자동·정기결제(Recurrent)
 * 수단 등록 예약(v1), 등록 완료({@code recurrentId} 발급, v1), 등록 해지(v1), 등록 내역 조회(v1),
 * 주기별 과금 예약(v3) 및 과금 승인(v3) API를 1:1로 호출하는 클라이언트입니다.
 *
 * <p>자동결제로 승인된 거래의 취소·내역 조회·현금영수증·거래 완료는 네이버페이 공통 엔드포인트를 담당하는
 * {@link NaverPayPaymentClient}를 통해 호출합니다.
 *
 * @see <a href="https://docs.pay.naver.com/docs/recurrent-payment/recurrent-payment-overview">네이버페이 개발자문서 - 자동결제 개요</a>
 * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
 */
@Component
public class NaverPayRecurrentClient {

    private final RestClient restClient;
    private final NaverPayProperties properties;
    private final ObjectMapper objectMapper;
    private final String baseUrlOverride;
    private final String partnerPrefix;

    /**
     * 네이버페이 전용 {@link RestClient}, 프로퍼티 및 {@link ObjectMapper}를 주입받아 자동결제 클라이언트를 초기화합니다.
     *
     * @param restClient {@code naverPayRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     * @param properties 네이버페이 운영·샌드박스 URL, 파트너 접두사 및 타임아웃 프로퍼티
     * @param objectMapper 응답 및 오류 역직렬화용 {@link ObjectMapper}
     */
    @Autowired
    public NaverPayRecurrentClient(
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
    private NaverPayRecurrentClient(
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
     * @return 대상 환경 URL이 바인딩된 {@link NaverPayRecurrentClient} 뷰
     * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
     */
    public NaverPayRecurrentClient forEnvironment(EndpointEnvironment environment) {
        return new NaverPayRecurrentClient(
                restClient, properties, objectMapper, properties.resolveBaseUrl(environment), partnerPrefix);
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 파트너 경로 접두사와 {@link EndpointEnvironment}를
     * 함께 지정한 불변 클라이언트 뷰를 반환합니다.
     *
     * @param partnerPrefix 첫 경로 세그먼트 파트너 접두사
     * @param environment 호출할 대상 엔드포인트 환경
     * @return 파트너 경로와 환경이 바인딩된 {@link NaverPayRecurrentClient} 뷰
     * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
     */
    public NaverPayRecurrentClient forPartner(String partnerPrefix, EndpointEnvironment environment) {
        return new NaverPayRecurrentClient(
                restClient, properties, objectMapper, properties.resolveBaseUrl(environment), partnerPrefix);
    }

    /**
     * 하부 커넥션 풀·인터셉터를 공유하면서 검증된 커스텀 네이버페이 Base URL로 호출하는 불변 뷰를 반환합니다.
     *
     * @param baseUrlOverride 허용된 네이버페이 공식 HTTPS 도메인 또는 설정된 Origin과 일치하는 Base URL
     * @return 지정된 Base URL이 바인딩된 {@link NaverPayRecurrentClient} 뷰
     * @throws IllegalArgumentException 허용되지 않은 도메인·포트이거나 하위 경로가 포함된 경우
     * @see <a href="https://docs.pay.naver.com/docs/common/url-format">네이버페이 개발자문서 - API URL 형식</a>
     */
    public NaverPayRecurrentClient withBaseUrl(String baseUrlOverride) {
        String validated = NaverPayClientSupport.validateBaseUrlOverride(baseUrlOverride, properties);
        return new NaverPayRecurrentClient(restClient, properties, objectMapper, validated, partnerPrefix);
    }

    /**
     * Non-SDK 방식으로 자동결제 등록 예약을 요청하기 위해
     * {@code POST /{partner}/naverpay/payments/recurrent/regist/v1/reserve}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 자동결제 계정 인증 정보
     * @param request 자동결제 등록 예약 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 등록 예약번호({@code reserveId})를 담은 {@link NaverPayRecurrentRegistResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/more-information/non-sdk-integration/recurrent-regist-reserve">네이버페이 개발자문서 - 자동결제 등록 예약 (v1)</a>
     */
    public NaverPayRecurrentRegistResponse reserveRegistration(
            HttpAuth auth, NaverPayRecurrentRegistReserveRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "reserveRegistration",
                NaverPayFormEncoder.encodeRegistReserve(request), idempotencyKey, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayRecurrentRegistResponse.class,
                "/{partner}/naverpay/payments/recurrent/regist/v1/reserve", partnerPrefix);
    }

    /**
     * 등록창 인증 완료 후 전달받은 {@code reserveId}·{@code tempReceiptId}로 정식 자동결제 등록번호
     * ({@code recurrentId})를 발급받기 위해 {@code POST /{partner}/naverpay/payments/recurrent/regist/v1/approval}을 호출합니다.
     *
     * @param auth 스토어별 네이버페이 자동결제 계정 인증 정보
     * @param request 자동결제 등록 완료 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 정식 {@code recurrentId}를 포함한 {@link NaverPayRecurrentRegistResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/recurrent-payment/binding/recurrent-register-approval">네이버페이 개발자문서 - 자동결제 등록 완료 (v1)</a>
     */
    public NaverPayRecurrentRegistResponse approveRegistration(
            HttpAuth auth, NaverPayRecurrentRegistApprovalRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "approveRegistration",
                NaverPayFormEncoder.encodeRegistApproval(request), idempotencyKey, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayRecurrentRegistResponse.class,
                "/{partner}/naverpay/payments/recurrent/regist/v1/approval", partnerPrefix);
    }

    /**
     * 발급된 자동결제 등록번호({@code recurrentId})를 해지하기 위해
     * {@code POST /{partner}/naverpay/payments/recurrent/expire/v1/request}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 자동결제 계정 인증 정보
     * @param request 자동결제 등록 해지 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 해지된 {@code recurrentId}를 담은 {@link NaverPayRecurrentExpireResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}({@code Expired} 등)를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/recurrent-payment/binding/recurrent-expire-request">네이버페이 개발자문서 - 자동결제 등록 해지 (v1)</a>
     */
    public NaverPayRecurrentExpireResponse expireRegistration(
            HttpAuth auth, NaverPayRecurrentExpireRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "expireRegistration",
                NaverPayFormEncoder.encodeExpire(request), idempotencyKey, NaverPayClientSupport.SUCCESS_ONLY,
                NaverPayRecurrentExpireResponse.class,
                "/{partner}/naverpay/payments/recurrent/expire/v1/request", partnerPrefix);
    }

    /**
     * 자동결제 등록 상태 및 내역을 단건({@code recurrentId}) 또는 기간·상태 조건으로 조회하기 위해
     * {@code POST /{partner}/naverpay/payments/recurrent/v1/list}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 자동결제 계정 인증 정보
     * @param request 자동결제 등록 내역 조회 JSON 요청 DTO
     * @return 페이징된 자동결제 등록 목록을 담은 {@link NaverPayRecurrentListResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/recurrent-payment/binding/recurrent-regist-list">네이버페이 개발자문서 - 자동결제 등록 내역 조회 (v1)</a>
     */
    public NaverPayRecurrentListResponse listRegistrations(
            HttpAuth auth, NaverPayRecurrentListRequest request) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postJson(
                restClient, objectMapper, auth, baseUrlOverride, "listRegistrations",
                request, null, NaverPayClientSupport.SUCCESS_ONLY, NaverPayRecurrentListResponse.class,
                "/{partner}/naverpay/payments/recurrent/v1/list", partnerPrefix);
    }

    /**
     * 등록된 {@code recurrentId}에 대해 주기별 자동결제 과금을 예약하고 승인용 {@code paymentId}를 발급받기 위해
     * {@code POST /{partner}/naverpay/payments/recurrent/pay/v3/reserve}를 호출합니다.
     *
     * @param auth 스토어별 네이버페이 자동결제 계정 인증 정보
     * @param request 자동결제 과금 예약 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return {@code recurrentId}와 발급된 {@code paymentId}를 담은 {@link NaverPayRecurrentPayReserveResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/recurrent-payment/payment/recurrent-pay-reserve">네이버페이 개발자문서 - 자동결제 예약 (v3)</a>
     */
    public NaverPayRecurrentPayReserveResponse reserveRecurrentPayment(
            HttpAuth auth, NaverPayRecurrentPayReserveRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "reserveRecurrentPayment",
                NaverPayFormEncoder.encodeRecurrentPayReserve(request), idempotencyKey,
                NaverPayClientSupport.SUCCESS_ONLY, NaverPayRecurrentPayReserveResponse.class,
                "/{partner}/naverpay/payments/recurrent/pay/v3/reserve", partnerPrefix);
    }

    /**
     * 자동결제 과금 예약으로 발급받은 {@code paymentId}를 최종 승인 확정하기 위해
     * {@code POST /{partner}/naverpay/payments/recurrent/pay/v3/approval}을 호출합니다.
     *
     * @param auth 스토어별 네이버페이 자동결제 계정 인증 정보
     * @param request 자동결제 과금 승인 요청 DTO
     * @param idempotencyKey {@code X-NaverPay-Idempotency-Key} 헤더 값(선택)
     * @return 자동결제 승인 결과 상세를 포함한 {@link NaverPayApplyResponse}
     * @throws NaverPayApiException HTTP 오류 또는 실패 {@code code}({@code BankCheckTime} 등)를 수신한 경우
     * @throws NaverPayTransportException 타임아웃·네트워크 장애가 발생한 경우
     * @see <a href="https://docs.pay.naver.com/docs/recurrent-payment/payment/recurrent-pay-approval">네이버페이 개발자문서 - 자동결제 승인 (v3)</a>
     */
    public NaverPayApplyResponse approveRecurrentPayment(
            HttpAuth auth, NaverPayRecurrentPayApprovalRequest request, String idempotencyKey) {
        Objects.requireNonNull(auth, "auth must not be null");
        Objects.requireNonNull(request, "request must not be null");
        return NaverPayClientSupport.postForm(
                restClient, objectMapper, auth, baseUrlOverride, "approveRecurrentPayment",
                NaverPayFormEncoder.encodeRecurrentPayApproval(request), idempotencyKey,
                NaverPayClientSupport.SUCCESS_ONLY, NaverPayApplyResponse.class,
                "/{partner}/naverpay/payments/recurrent/pay/v3/approval", partnerPrefix);
    }
}
