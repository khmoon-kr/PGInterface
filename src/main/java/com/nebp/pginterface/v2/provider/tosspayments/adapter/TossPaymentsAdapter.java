package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import com.nebp.pginterface.v2.core.domain.EbpPaymentMethodType;
import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.PaymentIntentCommand;
import com.nebp.pginterface.v2.core.domain.PaymentResultStatus;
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

@Service("v2TossPaymentsAdapter")
public class TossPaymentsAdapter {

    private final TossPaymentsClient client;
    private final BillingKeyCrypto billingKeyCrypto;
    private final SavedPaymentMethodPort savedPaymentMethodPort;

    public TossPaymentsAdapter(
            TossPaymentsClient client,
            BillingKeyCrypto billingKeyCrypto,
            SavedPaymentMethodPort savedPaymentMethodPort
    ) {
        this.client = client;
        this.billingKeyCrypto = billingKeyCrypto;
        this.savedPaymentMethodPort = savedPaymentMethodPort;
    }

    public PaymentExecutionResult execute(PaymentIntentCommand intent) {
        Objects.requireNonNull(intent, "intent must not be null");
        Objects.requireNonNull(intent.methodType(), "methodType must not be null");
        Objects.requireNonNull(intent.mode(), "mode must not be null");

        return switch (intent.mode()) {
            case PAY_NOW -> executePayNow(intent);
            case REGISTER_METHOD -> executeRegisterMethod(intent);
            case CHARGE_SAVED -> executeChargeSaved(intent);
        };
    }

    public PaymentExecutionResult cancel(
            String paymentKey,
            String orderId,
            String cancelReason,
            Long cancelAmount,
            String cancelRequestId
    ) {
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
            TossPaymentResponse response = client.cancel(paymentKey, request, cancelRequestId);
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

    public PaymentExecutionResult reconcileByOrderId(String orderId) {
        requireNonBlank(orderId, "orderId");

        try {
            TossPaymentResponse payment = client.getPaymentByOrderId(orderId);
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

    private PaymentExecutionResult executePayNow(PaymentIntentCommand intent) {
        requireNonBlank(intent.paymentKey(), "paymentKey");
        requireNonBlank(intent.orderId(), "orderId");
        validateAmount(intent.expectedAmount(), intent.amount());

        TossConfirmRequest request = new TossConfirmRequest(
                intent.paymentKey(),
                intent.orderId(),
                intent.amount()
        );

        try {
            TossPaymentResponse response = client.confirm(request, intent.orderId());
            return verifyAndMapApprovedPayment(response, intent.orderId(), intent.expectedAmount(), null);
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    intent.orderId(),
                    intent.paymentKey(),
                    null,
                    "Network/timeout error during confirm: " + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException ex) {
            return handlePaymentException(ex, intent.orderId(), intent.paymentKey(), intent.expectedAmount(), null);
        }
    }

    private PaymentExecutionResult executeRegisterMethod(PaymentIntentCommand intent) {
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

        return executeBillingCharge(issueResponse.billingKey(), savedMethod.id(), intent);
    }

    private PaymentExecutionResult executeChargeSaved(PaymentIntentCommand intent) {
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
        return executeBillingCharge(plainBillingKey, savedMethod.id(), intent);
    }

    private PaymentExecutionResult executeBillingCharge(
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
            TossPaymentResponse response = client.chargeBilling(plainBillingKey, request, intent.orderId());
            return verifyAndMapApprovedPayment(response, intent.orderId(), intent.expectedAmount(), savedPaymentMethodId);
        } catch (ResourceAccessException ex) {
            return PaymentExecutionResult.unknown(
                    intent.orderId(),
                    null,
                    savedPaymentMethodId,
                    "Network/timeout error during billing charge: " + SensitiveDataMasker.maskFreeText(ex.getMessage())
            );
        } catch (TossApiException ex) {
            return handlePaymentException(ex, intent.orderId(), null, intent.expectedAmount(), savedPaymentMethodId);
        }
    }

    private PaymentExecutionResult handlePaymentException(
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
            return lookupIdempotently(orderId, paymentKey, expectedAmount, savedPaymentMethodId);
        }

        throw map4xxException(ex, savedPaymentMethodId);
    }

    private PaymentExecutionResult lookupIdempotently(
            String orderId,
            String paymentKey,
            Long expectedAmount,
            String savedPaymentMethodId
    ) {
        try {
            TossPaymentResponse existing = client.getPaymentByOrderId(orderId);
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
