package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.PaymentIntentCommand;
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
 * 코어 도메인의 결제 실행 커맨드({@link PaymentIntentCommand}), 취소 및 주문 대사 요청을
 * 스토어별 동적 인증 정보({@link PgCredentials})와 함께 토스페이먼츠 API 흐름으로
 * 조율(Orchestration)하는 서비스 어댑터입니다.
 *
 * <p>입력·금액 검증({@link TossPaymentsValidator}), 빌링키 암복호화·저장소 관리
 * ({@link TossPaymentsBillingKeyManager}), 응답 매핑({@link TossPaymentsResponseMapper}),
 * 오류 번역({@link TossPaymentsErrorTranslator})을 조합하여 각 실행 모드와
 * {@code ALREADY_PROCESSED_PAYMENT} 멱등 복구 흐름을 연결합니다.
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
        this.billingKeyManager = new TossPaymentsBillingKeyManager(billingKeyCrypto, savedPaymentMethodPort);
        this.responseMapper = new TossPaymentsResponseMapper();
        this.errorTranslator = new TossPaymentsErrorTranslator(savedPaymentMethodPort);
    }

    /**
     * 앞단에서 전달받은 스토어별 인증 정보({@link PgCredentials})와 결제 의도 커맨드의
     * 실행 모드({@code PAY_NOW}, {@code REGISTER_METHOD}, {@code CHARGE_SAVED})에 따라
     * 적절한 토스페이먼츠 결제·수단등록 플로우를 실행합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param intent 실행할 결제 의도 커맨드
     * @return 표준화된 {@link PaymentExecutionResult}
     */
    public PaymentExecutionResult execute(PgCredentials credentials, PaymentIntentCommand intent) {
        validator.validateCredentials(credentials);
        validator.validateIntentHeader(intent);

        return switch (intent.mode()) {
            case PAY_NOW -> executePayNow(credentials, intent);
            case REGISTER_METHOD -> executeRegisterMethod(credentials, intent);
            case CHARGE_SAVED -> executeChargeSaved(credentials, intent);
        };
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
            PgCredentials credentials,
            String paymentKey,
            String orderId,
            String cancelReason,
            Long cancelAmount,
            String cancelRequestId
    ) {
        validator.validateCredentials(credentials);
        validator.validateCancelInput(paymentKey, cancelReason, cancelAmount);

        TossPaymentsCancelRequest request = (cancelAmount == null)
                ? TossPaymentsCancelRequest.fullCancel(cancelReason)
                : TossPaymentsCancelRequest.partialCancel(cancelReason, cancelAmount);

        try {
            TossPaymentsPaymentResponse response = client.cancel(credentials, paymentKey, request, cancelRequestId);
            return responseMapper.toCancelResult(response, orderId, paymentKey);
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown("cancel", orderId, paymentKey, null, ex);
        } catch (TossPaymentsApiException ex) {
            if (ex.is5xxServerError()) {
                return errorTranslator.toServerUnknown("cancel", orderId, paymentKey, null, ex);
            }
            throw errorTranslator.translate4xx(ex, null);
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
     * 일반결제({@code PAY_NOW}) 커맨드를 검증하고 결제 승인 API를 호출합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param intent 일반결제 커맨드
     * @return 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executePayNow(PgCredentials credentials, PaymentIntentCommand intent) {
        validator.requireNonBlank(intent.paymentKey(), "paymentKey");
        validator.requireNonBlank(intent.orderId(), "orderId");
        validator.validateAmount(intent.expectedAmount(), intent.amount());

        TossPaymentsConfirmRequest request =
                new TossPaymentsConfirmRequest(intent.paymentKey(), intent.orderId(), intent.amount());
        try {
            TossPaymentsPaymentResponse response = client.confirm(credentials, request, intent.orderId());
            return responseMapper.toApprovedOrUnknown(response, intent.orderId(), intent.expectedAmount(), null);
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown("confirm", intent.orderId(), intent.paymentKey(), null, ex);
        } catch (TossPaymentsApiException ex) {
            return handlePaymentException(
                    credentials, ex, intent.orderId(), intent.paymentKey(), intent.expectedAmount(), null
            );
        }
    }

    /**
     * 결제수단 등록({@code REGISTER_METHOD}) 커맨드를 처리해 빌링키를 발급·저장하고,
     * {@code chargeImmediately}가 {@code true}이면 즉시 초회 결제를 수행합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param intent 결제수단 등록 커맨드
     * @return 수단 등록 완료, 즉시결제 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executeRegisterMethod(PgCredentials credentials, PaymentIntentCommand intent) {
        TossPaymentsMethodType methodType = validator.requireBillingCapableMethod(intent.methodType());
        validator.requireNonBlank(intent.authKey(), "authKey");
        validator.requireNonBlank(intent.customerKey(), "customerKey");
        if (intent.chargeImmediately()) {
            validator.requireNonBlank(intent.orderId(), "orderId");
            validator.validateAmount(intent.expectedAmount(), intent.amount());
        }

        TossPaymentsBillingIssueResponse issueResponse;
        try {
            issueResponse = client.issueBillingKey(
                    credentials, new TossPaymentsBillingIssueRequest(intent.authKey(), intent.customerKey())
            );
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown("billing key issuance", intent.orderId(), null, null, ex);
        } catch (TossPaymentsApiException ex) {
            if (ex.is5xxServerError()) {
                return errorTranslator.toServerUnknown("billing key issuance", intent.orderId(), null, null, ex);
            }
            throw errorTranslator.translate4xx(ex, null);
        }

        SavedPaymentMethod savedMethod = billingKeyManager.saveIssuedBillingKey(
                intent.customerKey(), methodType, issueResponse
        );
        if (!intent.chargeImmediately()) {
            return PaymentExecutionResult.methodRegistered(savedMethod.id());
        }
        PreparedBillingTarget target = new PreparedBillingTarget(
                issueResponse.billingKey(), savedMethod.id(), savedMethod.customerKey()
        );
        return executeBillingCharge(credentials, target, intent);
    }

    /**
     * 기저장 결제수단 결제({@code CHARGE_SAVED}) 커맨드를 검증한 뒤 빌링키를 복호화해 자동결제를 수행합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param intent 기저장 수단 결제 커맨드
     * @return 결제 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executeChargeSaved(PgCredentials credentials, PaymentIntentCommand intent) {
        validator.requireBillingCapableMethod(intent.methodType());
        validator.requireNonBlank(intent.savedPaymentMethodId(), "savedPaymentMethodId");
        validator.requireNonBlank(intent.orderId(), "orderId");
        validator.validateAmount(intent.expectedAmount(), intent.amount());

        PreparedBillingTarget target = billingKeyManager.resolveActiveBillingTarget(
                intent.savedPaymentMethodId(), intent.customerKey()
        );
        return executeBillingCharge(credentials, target, intent);
    }

    /**
     * 복호화된 빌링키 대상을 이용해 빌링 결제 API를 호출하고 응답·오류를 처리합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param target 복호화된 빌링키 및 고객 식별자
     * @param intent 결제 요청 커맨드
     * @return 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executeBillingCharge(
            PgCredentials credentials, PreparedBillingTarget target, PaymentIntentCommand intent
    ) {
        TossPaymentsBillingChargeRequest request = new TossPaymentsBillingChargeRequest(
                target.customerKey(), intent.amount(), intent.orderId(),
                intent.orderName(), intent.customerEmail(), intent.customerName()
        );
        try {
            TossPaymentsPaymentResponse response = client.chargeBilling(
                    credentials, target.plainBillingKey(), request, intent.orderId()
            );
            return responseMapper.toApprovedOrUnknown(
                    response, intent.orderId(), intent.expectedAmount(), target.savedPaymentMethodId()
            );
        } catch (ResourceAccessException ex) {
            return errorTranslator.toNetworkUnknown(
                    "billing charge", intent.orderId(), null, target.savedPaymentMethodId(), ex
            );
        } catch (TossPaymentsApiException ex) {
            return handlePaymentException(
                    credentials, ex, intent.orderId(), null, intent.expectedAmount(), target.savedPaymentMethodId()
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
            if (ex.is5xxServerError()) {
                return errorTranslator.toServerUnknown(operation, orderId, paymentKey, savedPaymentMethodId, ex);
            }
            throw errorTranslator.translate4xx(ex, savedPaymentMethodId);
        }
    }
}
