package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nebp.pginterface.v2.core.domain.EbpPaymentMethodType;
import com.nebp.pginterface.v2.core.domain.InMemorySavedPaymentMethodRepository;
import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.PaymentIntentCommand;
import com.nebp.pginterface.v2.core.domain.PaymentResultStatus;
import com.nebp.pginterface.v2.core.domain.ReconcileState;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethod;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodStatus;
import com.nebp.pginterface.v2.core.exception.PaymentAmountMismatchException;
import com.nebp.pginterface.v2.core.exception.PaymentErrorAction;
import com.nebp.pginterface.v2.core.exception.PgBusinessException;
import com.nebp.pginterface.v2.core.security.AesGcmBillingKeyCrypto;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsClient;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossEasyPayInfo;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossTransferInfo;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossApiException;
import java.net.SocketTimeoutException;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
class TossPaymentsAdapterTest {

    private static final String TEST_AES_KEY_BASE64 = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Mock
    private TossPaymentsClient client;

    private BillingKeyCrypto crypto;
    private InMemorySavedPaymentMethodRepository repository;
    private TossPaymentsAdapter adapter;

    @BeforeEach
    void setUp() {
        crypto = new AesGcmBillingKeyCrypto(TEST_AES_KEY_BASE64);
        repository = new InMemorySavedPaymentMethodRepository();
        adapter = new TossPaymentsAdapter(client, crypto, repository);
    }

    @Test
    void payNowSupportsTossPayAndQuickTransfer() {
        TossPaymentResponse tossPayResp = doneResponse(
                "pk_tosspay", "ORD-1", 15000L, new TossEasyPayInfo("토스페이", 15000L, 0L), null
        );
        when(client.confirm(new TossConfirmRequest("pk_tosspay", "ORD-1", 15000L), "ORD-1"))
                .thenReturn(tossPayResp);

        PaymentExecutionResult tossPayResult = adapter.execute(
                PaymentIntentCommand.payNow(EbpPaymentMethodType.TOSSPAY, "pk_tosspay", "ORD-1", 15000L, 15000L)
        );
        assertThat(tossPayResult.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(tossPayResult.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
        assertThat(tossPayResult.approvedAmount()).isEqualTo(15000L);
        assertThat(tossPayResult.rawResponseAs(TossPaymentResponse.class))
                .get()
                .extracting(res -> res.easyPay().provider())
                .isEqualTo("토스페이");

        TossPaymentResponse quickResp = doneResponse(
                "pk_quick", "ORD-2", 20000L, null, new TossTransferInfo("20", "COMPLETED")
        );
        when(client.confirm(new TossConfirmRequest("pk_quick", "ORD-2", 20000L), "ORD-2"))
                .thenReturn(quickResp);

        PaymentExecutionResult quickResult = adapter.execute(
                PaymentIntentCommand.payNow(EbpPaymentMethodType.QUICK_TRANSFER, "pk_quick", "ORD-2", 20000L, 20000L)
        );
        assertThat(quickResult.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(quickResult.rawResponseAs(TossPaymentResponse.class))
                .get()
                .extracting(res -> res.transfer().bankCode())
                .isEqualTo("20");
    }

    @Test
    void amountMismatchThrowsBeforeCallingClient() {
        PaymentIntentCommand tamperedIntent = PaymentIntentCommand.payNow(
                EbpPaymentMethodType.TOSSPAY, "pk_1", "ORD-MISMATCH", 15000L, 1000L
        );

        assertThatThrownBy(() -> adapter.execute(tamperedIntent))
                .isInstanceOf(PaymentAmountMismatchException.class)
                .satisfies(ex -> {
                    PaymentAmountMismatchException mismatch = (PaymentAmountMismatchException) ex;
                    assertThat(mismatch.getExpectedAmount()).isEqualTo(15000L);
                    assertThat(mismatch.getActualAmount()).isEqualTo(1000L);
                    assertThat(mismatch.isRetryable()).isFalse();
                });

        verifyNoInteractions(client);
    }

    @Test
    void registerMethodCaseAIssuesEncryptsAndSavesActiveMethodWithoutCharging() {
        TossBillingIssueResponse issueResponse = new TossBillingIssueResponse(
                "plain_billing_key_1",
                "CUST-100",
                "계좌이체",
                OffsetDateTime.parse("2026-12-10T20:56:00+09:00"),
                new TossTransferInfo("20", null),
                null
        );
        when(client.issueBillingKey(new TossBillingIssueRequest("auth_1", "CUST-100")))
                .thenReturn(issueResponse);

        PaymentExecutionResult result = adapter.execute(
                PaymentIntentCommand.registerMethodOnly(EbpPaymentMethodType.QUICK_TRANSFER, "auth_1", "CUST-100")
        );

        assertThat(result.status()).isEqualTo(PaymentResultStatus.METHOD_REGISTERED);
        assertThat(result.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
        assertThat(result.savedPaymentMethodId()).isNotBlank();

        SavedPaymentMethod saved = repository.findById(result.savedPaymentMethodId()).orElseThrow();
        assertThat(saved.status()).isEqualTo(SavedPaymentMethodStatus.ACTIVE);
        assertThat(saved.bankCode()).isEqualTo("20");
        assertThat(saved.encryptedBillingKey()).isNotEqualTo("plain_billing_key_1");
        assertThat(crypto.decrypt(saved.encryptedBillingKey())).isEqualTo("plain_billing_key_1");

        verify(client).issueBillingKey(new TossBillingIssueRequest("auth_1", "CUST-100"));
    }

    @Test
    void registerMethodCaseBIssuesSavesAndImmediatelyCharges() {
        TossBillingIssueResponse issueResponse = new TossBillingIssueResponse(
                "plain_billing_key_case_b",
                "CUST-200",
                "계좌이체",
                OffsetDateTime.parse("2026-12-10T20:56:00+09:00"),
                new TossTransferInfo("88", null),
                null
        );
        when(client.issueBillingKey(new TossBillingIssueRequest("auth_b", "CUST-200")))
                .thenReturn(issueResponse);

        TossPaymentResponse chargeResponse = doneResponse(
                "pk_case_b", "ORD-CASE-B", 30000L, null, new TossTransferInfo("88", "COMPLETED")
        );
        when(client.chargeBilling(
                eq("plain_billing_key_case_b"),
                eq(new TossBillingChargeRequest("CUST-200", 30000L, "ORD-CASE-B", "첫 구독 결제", "a@b.com", "김철수")),
                eq("ORD-CASE-B")
        )).thenReturn(chargeResponse);

        PaymentExecutionResult result = adapter.execute(
                PaymentIntentCommand.registerMethodAndCharge(
                        EbpPaymentMethodType.QUICK_TRANSFER,
                        "auth_b",
                        "CUST-200",
                        "ORD-CASE-B",
                        "첫 구독 결제",
                        30000L,
                        30000L,
                        "a@b.com",
                        "김철수"
                )
        );

        assertThat(result.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(result.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
        assertThat(result.paymentKey()).isEqualTo("pk_case_b");
        assertThat(result.savedPaymentMethodId()).isNotBlank();
        assertThat(repository.findById(result.savedPaymentMethodId())).isPresent();
    }

    @Test
    void chargeSavedDecryptsStoredBillingKeyAndCharges() {
        String encrypted = crypto.encrypt("stored_billing_key_abc");
        SavedPaymentMethod stored = repository.save(new SavedPaymentMethod(
                "pm_001",
                "CUST-300",
                EbpPaymentMethodType.QUICK_TRANSFER,
                encrypted,
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));

        TossPaymentResponse chargeResponse = doneResponse(
                "pk_saved_1", "ORD-SAVED-1", 12000L, null, new TossTransferInfo("20", "COMPLETED")
        );
        when(client.chargeBilling(
                eq("stored_billing_key_abc"),
                eq(new TossBillingChargeRequest("CUST-300", 12000L, "ORD-SAVED-1", "월정액", "u@e.com", "홍길동")),
                eq("ORD-SAVED-1")
        )).thenReturn(chargeResponse);

        PaymentExecutionResult result = adapter.execute(
                PaymentIntentCommand.chargeSaved(
                        EbpPaymentMethodType.QUICK_TRANSFER,
                        stored.id(),
                        "CUST-300",
                        "ORD-SAVED-1",
                        "월정액",
                        12000L,
                        12000L,
                        "u@e.com",
                        "홍길동"
                )
        );

        assertThat(result.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(result.savedPaymentMethodId()).isEqualTo("pm_001");
        assertThat(result.approvedAmount()).isEqualTo(12000L);
    }

    @Test
    void timeoutAnd5xxReturnUnknownPendingReconcileAndReconcileResolvesStatus() {
        when(client.confirm(any(), eq("ORD-TIMEOUT")))
                .thenThrow(new ResourceAccessException("Read timed out", new SocketTimeoutException("Read timed out")));

        PaymentExecutionResult timeoutResult = adapter.execute(
                PaymentIntentCommand.payNow(EbpPaymentMethodType.TOSSPAY, "pk_to", "ORD-TIMEOUT", 15000L, 15000L)
        );
        assertThat(timeoutResult.status()).isEqualTo(PaymentResultStatus.UNKNOWN);
        assertThat(timeoutResult.reconcileState()).isEqualTo(ReconcileState.PENDING_RECONCILE);

        when(client.confirm(any(), eq("ORD-5XX")))
                .thenThrow(new TossApiException(HttpStatus.SERVICE_UNAVAILABLE, "PROVIDER_ERROR", "일시 장애"));

        PaymentExecutionResult serverErrResult = adapter.execute(
                PaymentIntentCommand.payNow(EbpPaymentMethodType.QUICK_TRANSFER, "pk_5xx", "ORD-5XX", 15000L, 15000L)
        );
        assertThat(serverErrResult.status()).isEqualTo(PaymentResultStatus.UNKNOWN);
        assertThat(serverErrResult.reconcileState()).isEqualTo(ReconcileState.PENDING_RECONCILE);

        when(client.cancel(eq("pk_cancel"), any(TossCancelRequest.class), eq("CAN-TO")))
                .thenThrow(new ResourceAccessException("Read timed out"));
        PaymentExecutionResult cancelTimeoutResult = adapter.cancel("pk_cancel", "ORD-CAN", "고객 취소", null, "CAN-TO");
        assertThat(cancelTimeoutResult.status()).isEqualTo(PaymentResultStatus.UNKNOWN);
        assertThat(cancelTimeoutResult.reconcileState()).isEqualTo(ReconcileState.PENDING_RECONCILE);

        when(client.getPaymentByOrderId("ORD-TIMEOUT"))
                .thenReturn(doneResponse("pk_to", "ORD-TIMEOUT", 15000L, null, null));
        PaymentExecutionResult reconciled = adapter.reconcileByOrderId("ORD-TIMEOUT");
        assertThat(reconciled.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(reconciled.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);

        when(client.getPaymentByOrderId("ORD-MISSING"))
                .thenThrow(new TossApiException(HttpStatus.NOT_FOUND, "NOT_FOUND_PAYMENT", "존재하지 않는 결제입니다."));
        PaymentExecutionResult notFound = adapter.reconcileByOrderId("ORD-MISSING");
        assertThat(notFound.status()).isEqualTo(PaymentResultStatus.NOT_FOUND);
        assertThat(notFound.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
    }

    @Test
    void alreadyProcessedPaymentTriggersIdempotentOrderLookup() {
        when(client.confirm(any(), eq("ORD-DUP")))
                .thenThrow(new TossApiException(HttpStatus.BAD_REQUEST, "ALREADY_PROCESSED_PAYMENT", "이미 처리된 결제"));
        when(client.getPaymentByOrderId("ORD-DUP"))
                .thenReturn(doneResponse("pk_dup", "ORD-DUP", 15000L, null, null));

        PaymentExecutionResult result = adapter.execute(
                PaymentIntentCommand.payNow(EbpPaymentMethodType.TOSSPAY, "pk_dup", "ORD-DUP", 15000L, 15000L)
        );

        assertThat(result.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(result.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
        assertThat(result.paymentKey()).isEqualTo("pk_dup");
    }

    @Test
    void invalidAndDeletedBillingKeyDeactivateSavedPaymentMethod() {
        String encrypted = crypto.encrypt("dead_billing_key");
        repository.save(new SavedPaymentMethod(
                "pm_dead_1",
                "CUST-400",
                EbpPaymentMethodType.QUICK_TRANSFER,
                encrypted,
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));

        when(client.chargeBilling(eq("dead_billing_key"), any(), eq("ORD-DEAD-1")))
                .thenThrow(new TossApiException(HttpStatus.BAD_REQUEST, "INVALID_BILLING_KEY", "유효하지 않은 빌링키"));

        assertThatThrownBy(() -> adapter.execute(
                PaymentIntentCommand.chargeSaved(
                        EbpPaymentMethodType.QUICK_TRANSFER,
                        "pm_dead_1",
                        "CUST-400",
                        "ORD-DEAD-1",
                        "구독",
                        10000L,
                        10000L,
                        null,
                        null
                )
        ))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.isRetryable()).isFalse();
                    assertThat(biz.getRecommendedAction()).isEqualTo(PaymentErrorAction.DEACTIVATE_PAYMENT_METHOD);
                });

        assertThat(repository.findById("pm_dead_1").orElseThrow().status())
                .isEqualTo(SavedPaymentMethodStatus.INACTIVE);

        repository.save(new SavedPaymentMethod(
                "pm_dead_2",
                "CUST-401",
                EbpPaymentMethodType.QUICK_TRANSFER,
                crypto.encrypt("deleted_billing_key"),
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));
        when(client.chargeBilling(eq("deleted_billing_key"), any(), eq("ORD-DEAD-2")))
                .thenThrow(new TossApiException(HttpStatus.BAD_REQUEST, "DELETED_BILLING_KEY", "삭제된 빌링키"));

        assertThatThrownBy(() -> adapter.execute(
                PaymentIntentCommand.chargeSaved(
                        EbpPaymentMethodType.QUICK_TRANSFER,
                        "pm_dead_2",
                        "CUST-401",
                        "ORD-DEAD-2",
                        "구독",
                        10000L,
                        10000L,
                        null,
                        null
                )
        ))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> assertThat(((PgBusinessException) ex).getRecommendedAction())
                        .isEqualTo(PaymentErrorAction.DEACTIVATE_PAYMENT_METHOD));

        assertThat(repository.findById("pm_dead_2").orElseThrow().status())
                .isEqualTo(SavedPaymentMethodStatus.INACTIVE);
    }

    @Test
    void businessErrorCodesMapToExpectedActions() {
        when(client.cancel(eq("pk_old"), any(), eq("CAN-1")))
                .thenThrow(new TossApiException(HttpStatus.BAD_REQUEST, "NOT_CANCELABLE_PAYMENT", "취소 가능 기한 경과"));

        assertThatThrownBy(() -> adapter.cancel("pk_old", "ORD-OLD", "취소", null, "CAN-1"))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.isRetryable()).isFalse();
                    assertThat(biz.getRecommendedAction()).isEqualTo(PaymentErrorAction.FALLBACK_MANUAL_REFUND);
                });

        when(client.cancel(eq("pk_amt"), any(), eq("CAN-2")))
                .thenThrow(new TossApiException(HttpStatus.BAD_REQUEST, "NOT_CANCELABLE_AMOUNT", "취소 금액 초과"));

        assertThatThrownBy(() -> adapter.cancel("pk_amt", "ORD-AMT", "취소", 999999L, "CAN-2"))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> assertThat(((PgBusinessException) ex).getRecommendedAction())
                        .isEqualTo(PaymentErrorAction.FALLBACK_MANUAL_REFUND));

        when(client.confirm(any(), eq("ORD-EXP")))
                .thenThrow(new TossApiException(HttpStatus.NOT_FOUND, "NOT_FOUND_PAYMENT_SESSION", "만료된 결제 세션"));

        assertThatThrownBy(() -> adapter.execute(
                PaymentIntentCommand.payNow(EbpPaymentMethodType.TOSSPAY, "pk_exp", "ORD-EXP", 10000L, 10000L)
        ))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.isRetryable()).isFalse();
                    assertThat(biz.getRecommendedAction()).isEqualTo(PaymentErrorAction.REINITIATE_PAYMENT);
                });

        when(client.issueBillingKey(any()))
                .thenThrow(new TossApiException(HttpStatus.BAD_REQUEST, "PROVIDER_ERROR", "은행망 일시 오류"));

        assertThatThrownBy(() -> adapter.execute(
                PaymentIntentCommand.registerMethodOnly(EbpPaymentMethodType.QUICK_TRANSFER, "auth_err", "CUST-ERR")
        ))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.isRetryable()).isTrue();
                    assertThat(biz.getRecommendedAction()).isEqualTo(PaymentErrorAction.EVALUATE_RETRY);
                });
    }

    @Test
    void billingChargeTimeoutMasksBillingKeyInUnresolvedReason() {
        String encrypted = crypto.encrypt("stored_secret_bk_999");
        repository.save(new SavedPaymentMethod(
                "pm_timeout_bk",
                "CUST-TO",
                EbpPaymentMethodType.QUICK_TRANSFER,
                encrypted,
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));

        when(client.chargeBilling(eq("stored_secret_bk_999"), any(), eq("ORD-BK-TO")))
                .thenThrow(new ResourceAccessException(
                        "I/O error on POST request for \"https://api.tosspayments.com/v1/billing/stored_secret_bk_999\": Read timed out"
                ));

        PaymentExecutionResult result = adapter.execute(
                PaymentIntentCommand.chargeSaved(
                        EbpPaymentMethodType.QUICK_TRANSFER,
                        "pm_timeout_bk",
                        "CUST-TO",
                        "ORD-BK-TO",
                        "정기 결제",
                        15000L,
                        15000L,
                        null,
                        null
                )
        );

        assertThat(result.status()).isEqualTo(PaymentResultStatus.UNKNOWN);
        assertThat(result.reconcileState()).isEqualTo(ReconcileState.PENDING_RECONCILE);
        assertThat(result.unresolvedReason())
                .doesNotContain("stored_secret_bk_999")
                .contains("/v1/billing/[MASKED]");
    }

    @Test
    void alreadyProcessedPaymentWithMismatchedTotalAmountThrowsAmountMismatch() {
        when(client.confirm(any(), eq("ORD-DUP-TAMPER")))
                .thenThrow(new TossApiException(HttpStatus.BAD_REQUEST, "ALREADY_PROCESSED_PAYMENT", "이미 처리된 결제"));
        when(client.getPaymentByOrderId("ORD-DUP-TAMPER"))
                .thenReturn(doneResponse("pk_dup_tamper", "ORD-DUP-TAMPER", 1000L, null, null));

        assertThatThrownBy(() -> adapter.execute(
                PaymentIntentCommand.payNow(EbpPaymentMethodType.TOSSPAY, "pk_dup_tamper", "ORD-DUP-TAMPER", 15000L, 15000L)
        ))
                .isInstanceOf(PaymentAmountMismatchException.class)
                .satisfies(ex -> {
                    PaymentAmountMismatchException mismatch = (PaymentAmountMismatchException) ex;
                    assertThat(mismatch.getExpectedAmount()).isEqualTo(15000L);
                    assertThat(mismatch.getActualAmount()).isEqualTo(1000L);
                });
    }

    private TossPaymentResponse doneResponse(
            String paymentKey,
            String orderId,
            long amount,
            TossEasyPayInfo easyPay,
            TossTransferInfo transfer
    ) {
        return new TossPaymentResponse(
                paymentKey,
                orderId,
                "테스트 주문",
                "DONE",
                easyPay != null ? "간편결제" : "계좌이체",
                amount,
                amount,
                OffsetDateTime.parse("2026-12-10T20:54:00+09:00"),
                OffsetDateTime.parse("2026-12-10T20:55:00+09:00"),
                easyPay,
                transfer,
                null,
                List.of()
        );
    }
}
