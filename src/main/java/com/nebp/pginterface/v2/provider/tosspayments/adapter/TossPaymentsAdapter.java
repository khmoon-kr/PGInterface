package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.EbpPaymentMethodType;
import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.PaymentIntentCommand;
import com.nebp.pginterface.v2.core.domain.PaymentResultStatus;
import com.nebp.pginterface.v2.core.domain.PgCredentials;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethod;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodPort;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodStatus;
import com.nebp.pginterface.v2.core.exception.PaymentAmountMismatchException;
import com.nebp.pginterface.v2.core.exception.PaymentErrorAction;
import com.nebp.pginterface.v2.core.exception.PgBusinessException;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsClient;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentResponse;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossApiException;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossErrorCode;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;

/**
 * 코어 도메인의 결제 실행 커맨드({@link PaymentIntentCommand}), 취소 및 주문 대사 요청을
 * 스토어별 동적 인증 정보({@link PgCredentials})와 함께 토스페이먼츠 API 흐름으로 오케스트레이션하는
 * 서비스 어댑터입니다.
 *
 * <p>주요 책임은 다음과 같습니다.
 * <ul>
 *   <li>요청마다 전달받은 {@link PgCredentials} 검증 및 승인·수단등록·과금·취소·대사 전 경로 전파</li>
 *   <li>실행 모드({@code PAY_NOW}, {@code REGISTER_METHOD}, {@code CHARGE_SAVED})별 플로우 라우팅</li>
 *   <li>PG 호출 전·후 원장 금액({@code expectedAmount}) 일치 검증 및 승인 상태({@code DONE}) 검증</li>
 *   <li>타임아웃·{@code 5xx} 발생 시 실패로 확정하지 않고 {@code UNKNOWN}({@code PENDING_RECONCILE}) 반환</li>
 *   <li>{@code ALREADY_PROCESSED_PAYMENT} 수신 시 동일 {@link PgCredentials}로 주문 번호 조회 멱등 복구</li>
 *   <li>발급된 빌링키 암호화 저장 및 무효·삭제 빌링키 에러 시 수단 {@code INACTIVE} 전환</li>
 * </ul>
 */
@Service("v2TossPaymentsAdapter")
public class TossPaymentsAdapter {

    private final TossPaymentsClient client;
    private final BillingKeyCrypto billingKeyCrypto;
    private final SavedPaymentMethodPort savedPaymentMethodPort;

    /**
     * 토스페이먼츠 HTTP 클라이언트, 빌링키 암호화기 및 저장 결제수단 포트를 주입받아
     * 어댑터를 생성합니다.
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
        this.billingKeyCrypto = billingKeyCrypto;
        this.savedPaymentMethodPort = savedPaymentMethodPort;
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
        validateCredentials(credentials);
        Objects.requireNonNull(intent, "intent must not be null");
        Objects.requireNonNull(intent.methodType(), "methodType must not be null");
        Objects.requireNonNull(intent.mode(), "mode must not be null");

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
        validateCredentials(credentials);
        requireNonBlank(paymentKey, "paymentKey");
        requireNonBlank(cancelReason, "cancelReason");
        if (cancelAmount != null && cancelAmount <= 0) {
            throw new PgBusinessException(
                    "INVALID_CANCEL_AMOUNT",
                    "cancelAmount must be positive when provided",
                    false,
                    PaymentErrorAction.NONE
            );
        }

        TossCancelRequest request = (cancelAmount == null)
                ? TossCancelRequest.fullCancel(cancelReason)
                : TossCancelRequest.partialCancel(cancelReason, cancelAmount);

        try {
            TossPaymentResponse response = client.cancel(credentials, paymentKey, request, cancelRequestId);
            if (response == null) {
                return PaymentExecutionResult.unknown(
                        orderId,
                        paymentKey,
                        null,
                        "Empty PG cancel response"
                );
            }
            PaymentResultStatus cancelStatus = "PARTIAL_CANCELED".equalsIgnoreCase(response.status())
                    ? PaymentResultStatus.PARTIAL_CANCELED
                    : PaymentResultStatus.CANCELED;
            return PaymentExecutionResult.canceled(
                    cancelStatus,
                    response.orderId(),
                    response.paymentKey(),
                    response.totalAmount(),
                    response.balanceAmount(),
                    null,
                    response
            );
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    orderId,
                    paymentKey,
                    null,
                    "Network/timeout error during cancel: " + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException ex) {
            if (ex.is5xxServerError()) {
                return PaymentExecutionResult.unknown(
                        orderId,
                        paymentKey,
                        null,
                        "PG 5xx error during cancel [" + ex.getHttpStatus().value() + "] " + ex.getErrorCode()
                );
            }
            throw map4xxException(ex, null);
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
        validateCredentials(credentials);
        requireNonBlank(orderId, "orderId");

        try {
            TossPaymentResponse payment = client.getPaymentByOrderId(credentials, orderId);
            return mapQueriedPaymentResult(orderId, payment, null, null);
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    orderId,
                    null,
                    null,
                    "Network/timeout error during reconciliation: " + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException ex) {
            if (ex.getHttpStatus().value() == 404) {
                return PaymentExecutionResult.notFound(orderId);
            }
            if (ex.is5xxServerError()) {
                return PaymentExecutionResult.unknown(
                        orderId,
                        null,
                        null,
                        "PG 5xx error during reconciliation [" + ex.getHttpStatus().value() + "] " + ex.getErrorCode()
                );
            }
            throw map4xxException(ex, null);
        }
    }

    /**
     * 일반결제({@code PAY_NOW}) 커맨드의 필수 입력값 및 금액 일치 여부를 사전 검증한 뒤
     * 결제 승인 API를 호출하고 응답을 검증·매핑합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param intent 일반결제 커맨드
     * @return 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executePayNow(PgCredentials credentials, PaymentIntentCommand intent) {
        requireNonBlank(intent.paymentKey(), "paymentKey");
        requireNonBlank(intent.orderId(), "orderId");
        validateAmount(intent.expectedAmount(), intent.amount());

        TossConfirmRequest request = new TossConfirmRequest(
                intent.paymentKey(),
                intent.orderId(),
                intent.amount()
        );

        try {
            TossPaymentResponse response = client.confirm(credentials, request, intent.orderId());
            return verifyAndMapApprovedPayment(response, intent.orderId(), intent.expectedAmount(), null);
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    intent.orderId(),
                    intent.paymentKey(),
                    null,
                    "Network/timeout error during confirm: " + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException ex) {
            return handlePaymentException(
                    credentials,
                    ex,
                    intent.orderId(),
                    intent.paymentKey(),
                    intent.expectedAmount(),
                    null
            );
        }
    }

    /**
     * 결제수단 등록({@code REGISTER_METHOD}) 커맨드를 처리하여 빌링키를 발급·암호화 저장하고,
     * {@code chargeImmediately}가 {@code true}이면 즉시 초회 결제를 수행합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param intent 결제수단 등록 커맨드
     * @return 수단 등록 완료, 즉시결제 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executeRegisterMethod(PgCredentials credentials, PaymentIntentCommand intent) {
        validateBillingCapableMethod(intent.methodType());
        requireNonBlank(intent.authKey(), "authKey");
        requireNonBlank(intent.customerKey(), "customerKey");

        if (intent.chargeImmediately()) {
            requireNonBlank(intent.orderId(), "orderId");
            validateAmount(intent.expectedAmount(), intent.amount());
        }

        TossBillingIssueResponse issueResponse;
        try {
            issueResponse = client.issueBillingKey(
                    credentials,
                    new TossBillingIssueRequest(intent.authKey(), intent.customerKey())
            );
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    intent.orderId(),
                    null,
                    null,
                    "Network/timeout error during billing key issuance: "
                            + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException ex) {
            if (ex.is5xxServerError()) {
                return PaymentExecutionResult.unknown(
                        intent.orderId(),
                        null,
                        null,
                        "PG 5xx error during billing key issuance [" + ex.getHttpStatus().value() + "] " + ex.getErrorCode()
                );
            }
            throw map4xxException(ex, null);
        }

        String encryptedBillingKey = billingKeyCrypto.encrypt(issueResponse.billingKey());
        String bankCode = issueResponse.transfer() != null ? issueResponse.transfer().bankCode() : null;
        SavedPaymentMethod savedMethod = new SavedPaymentMethod(
                UUID.randomUUID().toString(),
                intent.customerKey(),
                intent.methodType(),
                encryptedBillingKey,
                bankCode,
                SavedPaymentMethodStatus.ACTIVE,
                issueResponse.authenticatedAt()
        );
        savedPaymentMethodPort.save(savedMethod);

        if (!intent.chargeImmediately()) {
            return PaymentExecutionResult.methodRegistered(savedMethod.id());
        }

        return executeBillingCharge(credentials, issueResponse.billingKey(), savedMethod.id(), intent);
    }

    /**
     * 기저장 결제수단 결제({@code CHARGE_SAVED}) 커맨드 실행 전 수단 존재 여부·활성 상태·소유자를 검증하고
     * 암호화된 빌링키를 복호화해 자동결제를 호출합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param intent 기저장 수단 결제 커맨드
     * @return 결제 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executeChargeSaved(PgCredentials credentials, PaymentIntentCommand intent) {
        validateBillingCapableMethod(intent.methodType());
        requireNonBlank(intent.savedPaymentMethodId(), "savedPaymentMethodId");
        requireNonBlank(intent.orderId(), "orderId");
        validateAmount(intent.expectedAmount(), intent.amount());

        SavedPaymentMethod savedMethod = savedPaymentMethodPort.findById(intent.savedPaymentMethodId())
                .orElseThrow(() -> new PgBusinessException(
                        "PAYMENT_METHOD_NOT_FOUND",
                        "Saved payment method not found: " + intent.savedPaymentMethodId(),
                        false,
                        PaymentErrorAction.NONE
                ));

        if (savedMethod.status() != SavedPaymentMethodStatus.ACTIVE) {
            throw new PgBusinessException(
                    "INACTIVE_PAYMENT_METHOD",
                    "Saved payment method is inactive: " + savedMethod.id(),
                    false,
                    PaymentErrorAction.REINITIATE_PAYMENT
            );
        }

        if (StringUtils.hasText(intent.customerKey())
                && !Objects.equals(savedMethod.customerKey(), intent.customerKey())) {
            throw new PgBusinessException(
                    "CUSTOMER_KEY_MISMATCH",
                    "customerKey does not match saved payment method owner",
                    false,
                    PaymentErrorAction.NONE
            );
        }

        String plainBillingKey = billingKeyCrypto.decrypt(savedMethod.encryptedBillingKey());
        return executeBillingCharge(credentials, plainBillingKey, savedMethod.id(), intent);
    }

    /**
     * 복호화된 평문 빌링키와 고객 식별자를 이용해 빌링 결제 API를 호출하고 결과를 검증·반환합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param plainBillingKey 평문 빌링키
     * @param savedPaymentMethodId 연관된 저장 결제수단 ID
     * @param intent 결제 요청 커맨드
     * @return 승인 또는 미확정 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult executeBillingCharge(
            PgCredentials credentials,
            String plainBillingKey,
            String savedPaymentMethodId,
            PaymentIntentCommand intent
    ) {
        String customerKey = StringUtils.hasText(intent.customerKey())
                ? intent.customerKey()
                : savedPaymentMethodPort.findById(savedPaymentMethodId)
                        .map(SavedPaymentMethod::customerKey)
                        .orElseThrow(() -> new PgBusinessException(
                                "MISSING_CUSTOMER_KEY",
                                "customerKey is required for billing charge",
                                false,
                                PaymentErrorAction.NONE
                        ));

        TossBillingChargeRequest request = new TossBillingChargeRequest(
                customerKey,
                intent.amount(),
                intent.orderId(),
                intent.orderName(),
                intent.customerEmail(),
                intent.customerName()
        );

        try {
            TossPaymentResponse response = client.chargeBilling(credentials, plainBillingKey, request, intent.orderId());
            return verifyAndMapApprovedPayment(response, intent.orderId(), intent.expectedAmount(), savedPaymentMethodId);
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    intent.orderId(),
                    null,
                    savedPaymentMethodId,
                    "Network/timeout error during billing charge: " + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException ex) {
            return handlePaymentException(
                    credentials,
                    ex,
                    intent.orderId(),
                    null,
                    intent.expectedAmount(),
                    savedPaymentMethodId
            );
        }
    }

    /**
     * 결제 승인 API 호출 중 발생한 {@link TossApiException}을 상태 코드와 에러 코드에 따라
     * 5xx 미확정 처리, {@code ALREADY_PROCESSED_PAYMENT} 멱등 조회 또는 4xx 비즈니스 예외로 분기합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param ex 토스 API 예외
     * @param orderId 주문 번호
     * @param paymentKey PG 결제 키(없으면 {@code null})
     * @param expectedAmount 원장 기대 금액
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @return 미확정 또는 멱등 복구 결과
     */
    private PaymentExecutionResult handlePaymentException(
            PgCredentials credentials,
            TossApiException ex,
            String orderId,
            String paymentKey,
            Long expectedAmount,
            String savedPaymentMethodId
    ) {
        if (ex.is5xxServerError()) {
            return PaymentExecutionResult.unknown(
                    orderId,
                    paymentKey,
                    savedPaymentMethodId,
                    "PG 5xx error [" + ex.getHttpStatus().value() + "] "
                            + ex.getErrorCode() + ": " + SensitiveDataMasker.maskFreeText(ex.getErrorMessage())
            );
        }

        if (ex.matches(TossErrorCode.ALREADY_PROCESSED_PAYMENT)) {
            return lookupIdempotently(credentials, orderId, paymentKey, expectedAmount, savedPaymentMethodId);
        }

        throw map4xxException(ex, savedPaymentMethodId);
    }

    /**
     * 중복 결제 오류 수신 시 동일한 스토어 {@link PgCredentials}로 주문 번호 기반 PG 거래 상태를
     * 재조회하여 원장 금액과 상태를 검증한 뒤 멱등 복구 결과를 반환합니다.
     *
     * @param credentials 스토어별 PG API 동적 인증 정보
     * @param orderId 조회할 주문 번호
     * @param paymentKey PG 결제 키(없으면 {@code null})
     * @param expectedAmount 원장 기대 금액
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @return 조회 기반 멱등 확정 결과 또는 재조회 장애 시 {@code UNKNOWN} 결과
     */
    private PaymentExecutionResult lookupIdempotently(
            PgCredentials credentials,
            String orderId,
            String paymentKey,
            Long expectedAmount,
            String savedPaymentMethodId
    ) {
        try {
            TossPaymentResponse existing = client.getPaymentByOrderId(credentials, orderId);
            return mapQueriedPaymentResult(orderId, existing, expectedAmount, savedPaymentMethodId);
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    orderId,
                    paymentKey,
                    savedPaymentMethodId,
                    "Network/timeout error during idempotent order lookup: "
                            + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException lookupEx) {
            if (lookupEx.is5xxServerError()) {
                return PaymentExecutionResult.unknown(
                        orderId,
                        paymentKey,
                        savedPaymentMethodId,
                        "PG 5xx error during idempotent lookup [" + lookupEx.getHttpStatus().value() + "]"
                );
            }
            throw map4xxException(lookupEx, savedPaymentMethodId);
        }
    }

    /**
     * PG 결제 응답의 총액과 원장 기대 금액 일치 여부를 재검증하고, 결제 상태가
     * {@code DONE}, 종결 실패({@code ABORTED}/{@code EXPIRED}), 또는 비종결 상태인지 분기 매핑합니다.
     *
     * @param payment PG 결제 응답 DTO
     * @param expectedOrderId 기대 주문 번호
     * @param expectedAmount 원장 기대 금액(대사 시 {@code null} 가능)
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @return 검증이 완료된 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult verifyAndMapApprovedPayment(
            TossPaymentResponse payment,
            String expectedOrderId,
            Long expectedAmount,
            String savedPaymentMethodId
    ) {
        if (payment == null) {
            return PaymentExecutionResult.unknown(
                    expectedOrderId,
                    null,
                    savedPaymentMethodId,
                    "Empty PG payment response"
            );
        }
        if (expectedAmount != null
                && (payment.totalAmount() == null || !expectedAmount.equals(payment.totalAmount()))) {
            throw new PaymentAmountMismatchException(
                    expectedAmount,
                    payment.totalAmount() != null ? payment.totalAmount() : 0L
            );
        }
        String status = payment.status();
        if ("DONE".equalsIgnoreCase(status)) {
            return toApprovedResult(payment, savedPaymentMethodId);
        }
        if ("ABORTED".equalsIgnoreCase(status) || "EXPIRED".equalsIgnoreCase(status)) {
            throw new PgBusinessException(
                    "PAYMENT_NOT_APPROVED",
                    "PG returned terminal non-approved status: " + status,
                    false,
                    PaymentErrorAction.REINITIATE_PAYMENT
            );
        }
        return PaymentExecutionResult.unknown(
                payment.orderId() != null ? payment.orderId() : expectedOrderId,
                payment.paymentKey(),
                savedPaymentMethodId,
                "Non-terminal PG status: " + status
        );
    }

    /**
     * 승인 완료({@code DONE}) 검증을 통과한 {@link TossPaymentResponse}를 코어 승인 결과로 변환합니다.
     *
     * @param payment PG 승인 응답 DTO
     * @param savedPaymentMethodId 사용된 저장 결제수단 ID(없으면 {@code null})
     * @return 승인 완료 상태의 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult toApprovedResult(TossPaymentResponse payment, String savedPaymentMethodId) {
        return PaymentExecutionResult.approved(
                payment.orderId(),
                payment.paymentKey(),
                payment.totalAmount(),
                payment.balanceAmount(),
                savedPaymentMethodId,
                payment
        );
    }

    /**
     * 주문 조회 응답({@code getPaymentByOrderId})이 취소 상태인지 승인/기타 상태인지 판별해
     * 적절한 코어 결과로 변환합니다.
     *
     * @param orderId 조회한 주문 번호
     * @param payment 조회 응답 DTO
     * @param expectedAmount 원장 기대 금액(일반 대사 시 {@code null})
     * @param savedPaymentMethodId 저장 결제수단 ID(없으면 {@code null})
     * @return 매핑된 {@link PaymentExecutionResult}
     */
    private PaymentExecutionResult mapQueriedPaymentResult(
            String orderId,
            TossPaymentResponse payment,
            Long expectedAmount,
            String savedPaymentMethodId
    ) {
        if (payment == null) {
            return expectedAmount != null
                    ? PaymentExecutionResult.unknown(orderId, null, savedPaymentMethodId, "Empty PG payment response")
                    : PaymentExecutionResult.notFound(orderId);
        }
        String status = payment.status();
        if ("CANCELED".equalsIgnoreCase(status) || "PARTIAL_CANCELED".equalsIgnoreCase(status)) {
            PaymentResultStatus resultStatus = "PARTIAL_CANCELED".equalsIgnoreCase(status)
                    ? PaymentResultStatus.PARTIAL_CANCELED
                    : PaymentResultStatus.CANCELED;
            return PaymentExecutionResult.canceled(
                    resultStatus,
                    payment.orderId(),
                    payment.paymentKey(),
                    payment.totalAmount(),
                    payment.balanceAmount(),
                    savedPaymentMethodId,
                    payment
            );
        }
        return verifyAndMapApprovedPayment(payment, orderId, expectedAmount, savedPaymentMethodId);
    }

    /**
     * 4xx {@link TossApiException}을 코어 {@link PgBusinessException}으로 변환하며,
     * {@code INVALID_BILLING_KEY}·{@code DELETED_BILLING_KEY}인 경우 해당 저장 결제수단을 즉시 비활성화합니다.
     *
     * @param ex 토스 API 4xx 예외
     * @param savedPaymentMethodId 비활성화 대상 저장 결제수단 ID(없으면 {@code null})
     * @return 재시도 여부와 권장 후속 조치가 설정된 {@link PgBusinessException}
     */
    private PgBusinessException map4xxException(TossApiException ex, String savedPaymentMethodId) {
        TossErrorCode matched = TossErrorCode.fromCode(ex.getErrorCode()).orElse(null);
        if (matched == null) {
            return new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.NONE,
                    ex
            );
        }

        return switch (matched) {
            case INVALID_BILLING_KEY, DELETED_BILLING_KEY -> {
                if (StringUtils.hasText(savedPaymentMethodId)) {
                    savedPaymentMethodPort.updateStatus(savedPaymentMethodId, SavedPaymentMethodStatus.INACTIVE);
                }
                yield new PgBusinessException(
                        ex.getErrorCode(),
                        ex.getErrorMessage(),
                        false,
                        PaymentErrorAction.DEACTIVATE_PAYMENT_METHOD,
                        ex
                );
            }
            case NOT_FOUND_PAYMENT_SESSION -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.REINITIATE_PAYMENT,
                    ex
            );
            case NOT_CANCELABLE_AMOUNT, NOT_CANCELABLE_PAYMENT -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.FALLBACK_MANUAL_REFUND,
                    ex
            );
            case PROVIDER_ERROR, FAILED_INTERNAL_SYSTEM_PROCESSING -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    true,
                    PaymentErrorAction.EVALUATE_RETRY,
                    ex
            );
            case ALREADY_PROCESSED_PAYMENT -> new PgBusinessException(
                    ex.getErrorCode(),
                    ex.getErrorMessage(),
                    false,
                    PaymentErrorAction.IDEMPOTENT_LOOKUP,
                    ex
            );
        };
    }

    /**
     * 빌링키 발급 및 저장 수단 결제 플로우가 {@code QUICK_TRANSFER} 수단에만 허용되는지 검증합니다.
     *
     * @param methodType 검증할 결제수단 유형
     */
    private void validateBillingCapableMethod(EbpPaymentMethodType methodType) {
        if (methodType != EbpPaymentMethodType.QUICK_TRANSFER) {
            throw new PgBusinessException(
                    "UNSUPPORTED_BILLING_METHOD",
                    "Billing registration and saved-method charging only support QUICK_TRANSFER, got: " + methodType,
                    false,
                    PaymentErrorAction.NONE
            );
        }
    }

    /**
     * 원장 기대 금액과 요청 결제 금액이 모두 양수이며 정확히 일치하는지 사전 검증합니다.
     *
     * @param expectedAmount 원장 기대 금액
     * @param actualAmount 실제 요청 금액
     */
    private void validateAmount(Long expectedAmount, Long actualAmount) {
        if (expectedAmount == null || actualAmount == null) {
            throw new PaymentAmountMismatchException(
                    "Both expectedAmount and amount are required",
                    expectedAmount != null ? expectedAmount : 0L,
                    actualAmount != null ? actualAmount : 0L
            );
        }
        if (expectedAmount <= 0 || actualAmount <= 0 || !expectedAmount.equals(actualAmount)) {
            throw new PaymentAmountMismatchException(expectedAmount, actualAmount);
        }
    }

    /**
     * 요청 앞단에서 전달된 스토어별 {@link PgCredentials}가 {@code null}이 아니며
     * 시크릿 키가 비어 있지 않은지 검증합니다.
     *
     * @param credentials 검증할 스토어별 PG API 동적 인증 정보
     */
    private void validateCredentials(PgCredentials credentials) {
        Objects.requireNonNull(credentials, "credentials must not be null");
        requireNonBlank(credentials.secretKey(), "secretKey");
    }

    /**
     * 필수 문자열 파라미터가 {@code null}이거나 공백뿐이 아닌지 검증합니다.
     *
     * @param value 검증할 문자열
     * @param fieldName 예외 메시지에 포함할 필드명
     */
    private void requireNonBlank(String value, String fieldName) {
        if (!StringUtils.hasText(value)) {
            throw new PgBusinessException(
                    "INVALID_REQUEST",
                    fieldName + " must not be blank",
                    false,
                    PaymentErrorAction.NONE
            );
        }
    }
}
