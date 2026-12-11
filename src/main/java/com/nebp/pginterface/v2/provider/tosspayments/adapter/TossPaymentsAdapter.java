package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.PgCredentials;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethod;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodPort;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import com.nebp.pginterface.v2.provider.tosspayments.adapter.TossPaymentsBillingKeyManager.PreparedBillingTarget;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsClient;
import com.nebp.pginterface.v2.provider.tosspayments.domain.TossPaymentsMethodType;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsPaymentResponse;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;

/**
 * 스토어별 동적 인증 정보({@link PgCredentials})와 결제 요청 인자를 직접 받아 토스페이먼츠
 * 일반결제 승인, 빌링키 등록·과금, 취소 및 주문 대사 흐름을 조율(Orchestration)하는 서비스 어댑터입니다.
 *
 * <p>입력·금액 검증({@link TossPaymentsValidator}), 빌링키 암복호화·저장소 관리
 * ({@link TossPaymentsBillingKeyManager}), 응답 매핑({@link TossPaymentsResponseMapper}),
 * 오류 번역({@link TossPaymentsErrorTranslator})을 조합하여 {@code ALREADY_PROCESSED_PAYMENT}
 * 멱등 복구와 장애 시 {@code UNKNOWN} 안전 보호를 제공합니다.
 */
@Service("v2TossPaymentsAdapter")
public class TossPaymentsAdapter {

    private final TossPaymentsClient client;
    private final TossPaymentsValidator validator;
    private final TossPaymentsBillingKeyManager billingKeyManager;
    private final TossPaymentsResponseMapper responseMapper;
    private final TossPaymentsErrorTranslator errorTranslator;

    /**
     * 토스페이먼츠 HTTP 클라이언트, 빌링키 암호화기 및 저장 결제수단 포트를 주입받아
     * 어댑터와 단일 책임 협력 컴포넌트들을 초기화합니다.
     *
     * @param client 토스페이먼츠 REST API 클라이언트
     * @param billingKeyCrypto 빌링키 암복호화 포트
     * @param savedPaymentMethodPort 저장 결제수단 영속화 포트
     */
    public TossPaymentsAdapter(
            TossPaymentsClient client,
            BillingKeyCrypto billingKeyCrypto,
            SavedPaymentMethodPort savedPaymentMethodPort
    ) {
        this.client = client;
        this.validator = new TossPaymentsValidator();
        this.billingKeyManager = new TossPaymentsBillingKeyManager(billingKeyCrypto, savedPaymentMethodPort, validator);
        this.responseMapper = new TossPaymentsResponseMapper();
        this.errorTranslator = new TossPaymentsErrorTranslator(savedPaymentMethodPort);
    }

    /**
     * 결제창 인증이 끝난 일반결제 건의 원장 기대 금액을 검증한 뒤 토스페이먼츠 승인 API를 호출합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param methodType 토스페이먼츠 결제수단 유형({@code TOSSPAY}, {@code QUICK_TRANSFER})
     * @param paymentKey 결제창 인증으로 전달받은 PG 결제 키
     * @param orderId 가맹점 주문 번호
     * @param expectedAmount 원장 기대 금액
     * @param amount 실제 요청 승인 금액
     * @return 승인 확정 또는 미확정({@code UNKNOWN}) {@link PaymentExecutionResult}
     */
    public PaymentExecutionResult confirm(
            PgCredentials credentials, TossPaymentsMethodType methodType,
            String paymentKey, String orderId, long expectedAmount, long amount
    ) {
        validator.validateConfirmInput(credentials, methodType, paymentKey, orderId, expectedAmount, amount);
        TossPaymentsConfirmRequest request = new TossPaymentsConfirmRequest(paymentKey, orderId, amount);
        try {
            TossPaymentsPaymentResponse response = client.confirm(credentials, request, orderId);
            return responseMapper.toApprovedOrUnknown(response, orderId, expectedAmount, null);
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown("confirm", orderId, paymentKey, null, ex);
        } catch (TossPaymentsApiException ex) {
            return handlePaymentException(credentials, ex, orderId, paymentKey, expectedAmount, null);
        }
    }

    /**
     * 결제 승인 없이 빌링키를 발급받아 암호화 저장({@code ACTIVE})만 수행합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param methodType 빌링을 지원하는 토스페이먼츠 결제수단 유형({@code QUICK_TRANSFER})
     * @param authKey 빌링키 발급용 1회성 인증 키
     * @param customerKey 가맹점 고객 식별자
     * @return 수단 등록 완료({@code METHOD_REGISTERED}) 또는 미확정 {@link PaymentExecutionResult}
     */
    public PaymentExecutionResult registerMethod(
            PgCredentials credentials, TossPaymentsMethodType methodType, String authKey, String customerKey
    ) {
        validator.validateRegisterInput(credentials, methodType, authKey, customerKey);
        TossPaymentsBillingIssueResponse issueResponse;
        try {
            issueResponse = client.issueBillingKey(credentials, new TossPaymentsBillingIssueRequest(authKey, customerKey));
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown("billing key issuance", null, null, null, ex);
        } catch (TossPaymentsApiException ex) {
            return errorTranslator.handleApiErrorOrThrow4xx("billing key issuance", null, null, null, ex);
        }
        SavedPaymentMethod savedMethod = billingKeyManager.saveIssuedBillingKey(customerKey, methodType, issueResponse);
        return PaymentExecutionResult.methodRegistered(savedMethod.id());
    }

    /**
     * 빌링키를 발급·암호화 저장한 직후 동일 빌링키로 초회 자동결제를 즉시 승인합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param methodType 빌링을 지원하는 토스페이먼츠 결제수단 유형({@code QUICK_TRANSFER})
     * @param authKey 빌링키 발급용 1회성 인증 키
     * @param customerKey 가맹점 고객 식별자
     * @param orderId 초회 결제 주문 번호
     * @param orderName 초회 결제 주문명
     * @param expectedAmount 원장 기대 금액
     * @param amount 요청 결제 금액
     * @param customerEmail 고객 이메일(선택)
     * @param customerName 고객명(선택)
     * @return 초회결제 승인 확정 또는 미확정 {@link PaymentExecutionResult}
     */
    public PaymentExecutionResult registerMethodAndCharge(
            PgCredentials credentials, TossPaymentsMethodType methodType, String authKey, String customerKey,
            String orderId, String orderName, long expectedAmount, long amount,
            String customerEmail, String customerName
    ) {
        validator.validateRegisterInput(credentials, methodType, authKey, customerKey);
        validator.requireNonBlank(orderId, "orderId");
        validator.validateAmount(expectedAmount, amount);

        TossPaymentsBillingIssueResponse issueResponse;
        try {
            issueResponse = client.issueBillingKey(credentials, new TossPaymentsBillingIssueRequest(authKey, customerKey));
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown("billing key issuance", orderId, null, null, ex);
        } catch (TossPaymentsApiException ex) {
            return errorTranslator.handleApiErrorOrThrow4xx("billing key issuance", orderId, null, null, ex);
        }

        SavedPaymentMethod savedMethod = billingKeyManager.saveIssuedBillingKey(customerKey, methodType, issueResponse);
        PreparedBillingTarget target = new PreparedBillingTarget(
                issueResponse.billingKey(), savedMethod.id(), savedMethod.customerKey()
        );
        TossPaymentsBillingChargeRequest chargeRequest = new TossPaymentsBillingChargeRequest(
                target.customerKey(), amount, orderId, orderName, customerEmail, customerName
        );
        return executeBillingCharge(credentials, target, chargeRequest, expectedAmount);
    }

    /**
     * 기저장 결제수단 ID를 조회해 상태와 소유권을 검증하고 암호화된 빌링키를 복호화해 자동결제를 승인합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param savedPaymentMethodId 저장된 결제수단 식별자
     * @param customerKey 요청 고객 식별자(선택, 전달 시 소유권 일치 검증 수행)
     * @param orderId 가맹점 주문 번호
     * @param orderName 주문명
     * @param expectedAmount 원장 기대 금액
     * @param amount 요청 결제 금액
     * @param customerEmail 고객 이메일(선택)
     * @param customerName 고객명(선택)
     * @return 승인 확정 또는 미확정 {@link PaymentExecutionResult}
     */
    public PaymentExecutionResult chargeSavedMethod(
            PgCredentials credentials, String savedPaymentMethodId, String customerKey,
            String orderId, String orderName, long expectedAmount, long amount,
            String customerEmail, String customerName
    ) {
        validator.validateCredentials(credentials);
        validator.requireNonBlank(savedPaymentMethodId, "savedPaymentMethodId");
        validator.requireNonBlank(orderId, "orderId");
        validator.validateAmount(expectedAmount, amount);

        PreparedBillingTarget target = billingKeyManager.resolveActiveBillingTarget(savedPaymentMethodId, customerKey);
        TossPaymentsBillingChargeRequest chargeRequest = new TossPaymentsBillingChargeRequest(
                target.customerKey(), amount, orderId, orderName, customerEmail, customerName
        );
        return executeBillingCharge(credentials, target, chargeRequest, expectedAmount);
    }

    /**
     * 기존 승인 거래의 전액 취소 또는 부분 취소를 요청하고, 네트워크 오류·{@code 5xx} 시
     * 대사 대기({@code UNKNOWN}) 상태를 반환합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param paymentKey 취소할 거래의 PG 결제 키
     * @param orderId 연관 가맹점 주문 번호(미확정 결과 기록용)
     * @param cancelReason 취소 사유
     * @param cancelAmount 부분 취소 금액(전액 취소 시 {@code null})
     * @param cancelRequestId 멱등성 보장을 위한 취소 요청 식별 키
     * @return 취소 확정 또는 미확정 상태의 {@link PaymentExecutionResult}
     */
    public PaymentExecutionResult cancel(
            PgCredentials credentials, String paymentKey, String orderId,
            String cancelReason, Long cancelAmount, String cancelRequestId
    ) {
        validator.validateCancelInput(credentials, paymentKey, cancelReason, cancelAmount);
        TossPaymentsCancelRequest request = (cancelAmount == null)
                ? TossPaymentsCancelRequest.fullCancel(cancelReason)
                : TossPaymentsCancelRequest.partialCancel(cancelReason, cancelAmount);
        try {
            TossPaymentsPaymentResponse response = client.cancel(credentials, paymentKey, request, cancelRequestId);
            return responseMapper.toCancelResult(response, orderId, paymentKey);
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown("cancel", orderId, paymentKey, null, ex);
        } catch (TossPaymentsApiException ex) {
            return errorTranslator.handleApiErrorOrThrow4xx("cancel", orderId, paymentKey, null, ex);
        }
    }

    /**
     * 미확정({@code PENDING_RECONCILE}) 상태인 주문을 가맹점 주문 번호로 재조회하여
     * 실제 승인, 취소 또는 미존재({@code NOT_FOUND}) 상태로 대사·확정합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param orderId 대사할 가맹점 주문 번호
     * @return PG 실제 상태를 반영한 {@link PaymentExecutionResult}
     */
    public PaymentExecutionResult reconcileByOrderId(PgCredentials credentials, String orderId) {
        validator.validateCredentials(credentials);
        validator.requireNonBlank(orderId, "orderId");
        return queryByOrderId(credentials, orderId, null, null, null, true);
    }

    /**
     * 복호화된 빌링키 대상을 이용해 빌링 결제 API를 호출하고 응답·오류를 처리합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param target 복호화된 빌링키 및 고객 식별자
     * @param request 빌링 자동결제 요청 DTO
     * @param expectedAmount 원장 기대 금액
     * @return 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executeBillingCharge(
            PgCredentials credentials, PreparedBillingTarget target,
            TossPaymentsBillingChargeRequest request, long expectedAmount
    ) {
        try {
            TossPaymentsPaymentResponse response = client.chargeBilling(
                    credentials, target.plainBillingKey(), request, request.orderId()
            );
            return responseMapper.toApprovedOrUnknown(
                    response, request.orderId(), expectedAmount, target.savedPaymentMethodId()
            );
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown(
                    "billing charge", request.orderId(), null, target.savedPaymentMethodId(), ex
            );
        } catch (TossPaymentsApiException ex) {
            return handlePaymentException(
                    credentials, ex, request.orderId(), null, expectedAmount, target.savedPaymentMethodId()
            );
        }
    }

    /**
     * 결제 승인 API에서 발생한 {@link TossPaymentsApiException}을 5xx 미확정 처리,
     * {@code ALREADY_PROCESSED_PAYMENT} 멱등 조회 또는 4xx 비즈니스 예외 번역으로 분기합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param ex 토스페이먼츠 API 예외
     * @param orderId 주문 번호
     * @param paymentKey PG 결제 키(없으면 {@code null})
     * @param expectedAmount 원장 기대 금액
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @return 미확정 또는 멱등 복구 결과
     */
    private PaymentExecutionResult handlePaymentException(
            PgCredentials credentials, TossPaymentsApiException ex, String orderId,
            String paymentKey, Long expectedAmount, String savedPaymentMethodId
    ) {
        if (ex.is5xxServerError()) {
            return errorTranslator.toServerUnknown("payment", orderId, paymentKey, savedPaymentMethodId, ex);
        }
        if (ex.matches(TossPaymentsErrorCode.ALREADY_PROCESSED_PAYMENT)) {
            return queryByOrderId(credentials, orderId, paymentKey, expectedAmount, savedPaymentMethodId, false);
        }
        throw errorTranslator.translate4xx(ex, savedPaymentMethodId);
    }

    /**
     * 주문 번호로 PG 거래 상태를 조회하여 대사 또는 멱등 복구 결과를 생성합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param orderId 조회할 주문 번호
     * @param paymentKey PG 결제 키(없으면 {@code null})
     * @param expectedAmount 원장 기대 금액(일반 대사 시 {@code null})
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @param returnNotFoundOn404 HTTP 404 수신 시 {@code NOT_FOUND} 결과 반환 여부
     * @return 조회 기반 확정 결과 또는 장애 시 {@code UNKNOWN} 결과
     */
    private PaymentExecutionResult queryByOrderId(
            PgCredentials credentials, String orderId, String paymentKey,
            Long expectedAmount, String savedPaymentMethodId, boolean returnNotFoundOn404
    ) {
        String operation = returnNotFoundOn404 ? "reconciliation" : "idempotent order lookup";
        try {
            TossPaymentsPaymentResponse payment = client.getPaymentByOrderId(credentials, orderId);
            return responseMapper.toQueriedResult(orderId, payment, expectedAmount, savedPaymentMethodId);
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown(operation, orderId, paymentKey, savedPaymentMethodId, ex);
        } catch (TossPaymentsApiException ex) {
            if (returnNotFoundOn404 && ex.getHttpStatus().value() == 404) {
                return PaymentExecutionResult.notFound(orderId);
            }
            return errorTranslator.handleApiErrorOrThrow4xx(
                    operation, orderId, paymentKey, savedPaymentMethodId, ex
            );
        }
    }
}
