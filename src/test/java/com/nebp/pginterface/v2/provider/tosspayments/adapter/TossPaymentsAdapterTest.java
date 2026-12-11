package com.nebp.pginterface.v2.provider.tosspayments.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nebp.pginterface.v2.core.domain.InMemorySavedPaymentMethodRepository;
import com.nebp.pginterface.v2.core.domain.PaymentExecutionResult;
import com.nebp.pginterface.v2.core.domain.PaymentIntentCommand;
import com.nebp.pginterface.v2.core.domain.PaymentMethodType;
import com.nebp.pginterface.v2.core.domain.PaymentResultStatus;
import com.nebp.pginterface.v2.core.domain.PgCredentials;
import com.nebp.pginterface.v2.core.domain.ReconcileState;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethod;
import com.nebp.pginterface.v2.core.domain.SavedPaymentMethodStatus;
import com.nebp.pginterface.v2.core.exception.PaymentAmountMismatchException;
import com.nebp.pginterface.v2.core.exception.PaymentErrorAction;
import com.nebp.pginterface.v2.core.exception.PgBusinessException;
import com.nebp.pginterface.v2.core.security.AesGcmBillingKeyCrypto;
import com.nebp.pginterface.v2.core.security.BillingKeyCrypto;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsClient;
import com.nebp.pginterface.v2.provider.tosspayments.domain.TossPaymentsMethodType;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsBillingIssueResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsConfirmRequest;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsEasyPayInfo;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsPaymentResponse;
import com.nebp.pginterface.v2.provider.tosspayments.dto.TossPaymentsTransferInfo;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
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

/**
 * {@link TossPaymentsAdapter}의 스토어별 동적 인증 키({@link PgCredentials}) 전달,
 * 실행 모드 라우팅, 금액 검증, 멱등 복구, 미확정({@code UNKNOWN}) 보호,
 * 빌링키 암호화 저장·비활성화 및 마스킹 처리를 검증하는 단위 테스트입니다.
 */
@ExtendWith(MockitoExtension.class)
class TossPaymentsAdapterTest {

    private static final String TEST_AES_KEY_BASE64 = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final PgCredentials STORE_A_CREDENTIALS = PgCredentials.ofSecretKey("test_sk_store_a_111");
    private static final PgCredentials STORE_B_CREDENTIALS = PgCredentials.ofSecretKey("test_sk_store_b_222");

    @Mock
    private TossPaymentsClient client;

    private BillingKeyCrypto crypto;
    private InMemorySavedPaymentMethodRepository repository;
    private TossPaymentsAdapter adapter;

    /**
     * 각 테스트 전 암호화기, 인메모리 저장소 및 {@link TossPaymentsAdapter} 인스턴스를 초기화합니다.
     */
    @BeforeEach
    void setUp() {
        crypto = new AesGcmBillingKeyCrypto(TEST_AES_KEY_BASE64);
        repository = new InMemorySavedPaymentMethodRepository();
        adapter = new TossPaymentsAdapter(client, crypto, repository);
    }

    /**
     * 일반결제({@code PAY_NOW}) 모드에서 토스페이와 빠른계좌이체가 모두 정상 승인되고
     * 원본 응답 DTO 추출이 동작하는지 검증합니다.
     */
    @Test
    void payNowSupportsTossPayAndQuickTransfer() {
        TossPaymentsPaymentResponse tossPayResp = doneResponse(
                "pk_tosspay", "ORD-1", 15000L, new TossPaymentsEasyPayInfo("토스페이", 15000L, 0L), null
        );
        when(client.confirm(STORE_A_CREDENTIALS, new TossPaymentsConfirmRequest("pk_tosspay", "ORD-1", 15000L), "ORD-1"))
                .thenReturn(tossPayResp);

        PaymentExecutionResult tossPayResult = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.TOSSPAY, "pk_tosspay", "ORD-1", 15000L, 15000L)
        );
        assertThat(tossPayResult.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(tossPayResult.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
        assertThat(tossPayResult.approvedAmount()).isEqualTo(15000L);
        assertThat(tossPayResult.rawResponseAs(TossPaymentsPaymentResponse.class))
                .get()
                .extracting(res -> res.easyPay().provider())
                .isEqualTo("토스페이");

        TossPaymentsPaymentResponse quickResp = doneResponse(
                "pk_quick", "ORD-2", 20000L, null, new TossPaymentsTransferInfo("20", "COMPLETED")
        );
        when(client.confirm(STORE_A_CREDENTIALS, new TossPaymentsConfirmRequest("pk_quick", "ORD-2", 20000L), "ORD-2"))
                .thenReturn(quickResp);

        PaymentExecutionResult quickResult = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.QUICK_TRANSFER, "pk_quick", "ORD-2", 20000L, 20000L)
        );
        assertThat(quickResult.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(quickResult.rawResponseAs(TossPaymentsPaymentResponse.class))
                .get()
                .extracting(res -> res.transfer().bankCode())
                .isEqualTo("20");
    }

    /**
     * 원장 기대 금액과 요청 금액이 다르면 PG API를 호출하기 전에 즉시
     * {@link PaymentAmountMismatchException}이 발생하는지 검증합니다.
     */
    @Test
    void amountMismatchThrowsBeforeCallingClient() {
        PaymentIntentCommand tamperedIntent = PaymentIntentCommand.payNow(
                TossPaymentsMethodType.TOSSPAY, "pk_1", "ORD-MISMATCH", 15000L, 1000L
        );

        assertThatThrownBy(() -> adapter.execute(STORE_A_CREDENTIALS, tamperedIntent))
                .isInstanceOf(PaymentAmountMismatchException.class)
                .satisfies(ex -> {
                    PaymentAmountMismatchException mismatch = (PaymentAmountMismatchException) ex;
                    assertThat(mismatch.getExpectedAmount()).isEqualTo(15000L);
                    assertThat(mismatch.getActualAmount()).isEqualTo(1000L);
                    assertThat(mismatch.isRetryable()).isFalse();
                });

        verifyNoInteractions(client);
    }

    /**
     * 수단 등록 전용(Case A) 실행 시 빌링키 발급 후 평문이 아닌 암호문으로 저장되고
     * 결제 없이 {@code METHOD_REGISTERED}가 반환되는지 검증합니다.
     */
    @Test
    void registerMethodCaseAIssuesEncryptsAndSavesActiveMethodWithoutCharging() {
        TossPaymentsBillingIssueResponse issueResponse = new TossPaymentsBillingIssueResponse(
                "plain_billing_key_1",
                "CUST-100",
                "계좌이체",
                OffsetDateTime.parse("2026-12-10T20:56:00+09:00"),
                new TossPaymentsTransferInfo("20", null),
                null
        );
        when(client.issueBillingKey(STORE_A_CREDENTIALS, new TossPaymentsBillingIssueRequest("auth_1", "CUST-100")))
                .thenReturn(issueResponse);

        PaymentExecutionResult result = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.registerMethodOnly(TossPaymentsMethodType.QUICK_TRANSFER, "auth_1", "CUST-100")
        );

        assertThat(result.status()).isEqualTo(PaymentResultStatus.METHOD_REGISTERED);
        assertThat(result.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
        assertThat(result.savedPaymentMethodId()).isNotBlank();

        SavedPaymentMethod saved = repository.findById(result.savedPaymentMethodId()).orElseThrow();
        assertThat(saved.status()).isEqualTo(SavedPaymentMethodStatus.ACTIVE);
        assertThat(saved.bankCode()).isEqualTo("20");
        assertThat(saved.encryptedBillingKey()).isNotEqualTo("plain_billing_key_1");
        assertThat(crypto.decrypt(saved.encryptedBillingKey())).isEqualTo("plain_billing_key_1");

        verify(client).issueBillingKey(STORE_A_CREDENTIALS, new TossPaymentsBillingIssueRequest("auth_1", "CUST-100"));
    }

    /**
     * 수단 등록 및 즉시결제(Case B) 실행 시 빌링키 저장 직후 초회 결제가 승인되는지 검증합니다.
     */
    @Test
    void registerMethodCaseBIssuesSavesAndImmediatelyCharges() {
        TossPaymentsBillingIssueResponse issueResponse = new TossPaymentsBillingIssueResponse(
                "plain_billing_key_case_b",
                "CUST-200",
                "계좌이체",
                OffsetDateTime.parse("2026-12-10T20:56:00+09:00"),
                new TossPaymentsTransferInfo("88", null),
                null
        );
        when(client.issueBillingKey(STORE_A_CREDENTIALS, new TossPaymentsBillingIssueRequest("auth_b", "CUST-200")))
                .thenReturn(issueResponse);

        TossPaymentsPaymentResponse chargeResponse = doneResponse(
                "pk_case_b", "ORD-CASE-B", 30000L, null, new TossPaymentsTransferInfo("88", "COMPLETED")
        );
        when(client.chargeBilling(
                eq(STORE_A_CREDENTIALS),
                eq("plain_billing_key_case_b"),
                eq(new TossPaymentsBillingChargeRequest("CUST-200", 30000L, "ORD-CASE-B", "첫 구독 결제", "a@b.com", "김철수")),
                eq("ORD-CASE-B")
        )).thenReturn(chargeResponse);

        PaymentExecutionResult result = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.registerMethodAndCharge(
                        TossPaymentsMethodType.QUICK_TRANSFER,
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

    /**
     * 저장 수단 결제({@code CHARGE_SAVED}) 시 저장소의 암호화된 빌링키를 복호화해
     * 자동결제를 승인하는지 검증합니다.
     */
    @Test
    void chargeSavedDecryptsStoredBillingKeyAndCharges() {
        String encrypted = crypto.encrypt("stored_billing_key_abc");
        SavedPaymentMethod stored = repository.save(new SavedPaymentMethod(
                "pm_001",
                "CUST-300",
                TossPaymentsMethodType.QUICK_TRANSFER,
                encrypted,
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));

        TossPaymentsPaymentResponse chargeResponse = doneResponse(
                "pk_saved_1", "ORD-SAVED-1", 12000L, null, new TossPaymentsTransferInfo("20", "COMPLETED")
        );
        when(client.chargeBilling(
                eq(STORE_A_CREDENTIALS),
                eq("stored_billing_key_abc"),
                eq(new TossPaymentsBillingChargeRequest("CUST-300", 12000L, "ORD-SAVED-1", "월정액", "u@e.com", "홍길동")),
                eq("ORD-SAVED-1")
        )).thenReturn(chargeResponse);

        PaymentExecutionResult result = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.chargeSaved(
                        TossPaymentsMethodType.QUICK_TRANSFER,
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

    /**
     * 승인·취소 중 타임아웃이나 {@code 5xx} 발생 시 {@code UNKNOWN}({@code PENDING_RECONCILE})을 반환하고,
     * {@code reconcileByOrderId} 호출로 최종 상태를 확정할 수 있는지 검증합니다.
     */
    @Test
    void timeoutAnd5xxReturnUnknownPendingReconcileAndReconcileResolvesStatus() {
        when(client.confirm(eq(STORE_A_CREDENTIALS), any(), eq("ORD-TIMEOUT")))
                .thenThrow(new ResourceAccessException("Read timed out", new SocketTimeoutException("Read timed out")));

        PaymentExecutionResult timeoutResult = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.TOSSPAY, "pk_to", "ORD-TIMEOUT", 15000L, 15000L)
        );
        assertThat(timeoutResult.status()).isEqualTo(PaymentResultStatus.UNKNOWN);
        assertThat(timeoutResult.reconcileState()).isEqualTo(ReconcileState.PENDING_RECONCILE);

        when(client.confirm(eq(STORE_A_CREDENTIALS), any(), eq("ORD-5XX")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.SERVICE_UNAVAILABLE, "PROVIDER_ERROR", "일시 장애"));

        PaymentExecutionResult serverErrResult = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.QUICK_TRANSFER, "pk_5xx", "ORD-5XX", 15000L, 15000L)
        );
        assertThat(serverErrResult.status()).isEqualTo(PaymentResultStatus.UNKNOWN);
        assertThat(serverErrResult.reconcileState()).isEqualTo(ReconcileState.PENDING_RECONCILE);

        when(client.cancel(eq(STORE_A_CREDENTIALS), eq("pk_cancel"), any(TossPaymentsCancelRequest.class), eq("CAN-TO")))
                .thenThrow(new ResourceAccessException("Read timed out"));
        PaymentExecutionResult cancelTimeoutResult = adapter.cancel(
                STORE_A_CREDENTIALS, "pk_cancel", "ORD-CAN", "고객 취소", null, "CAN-TO"
        );
        assertThat(cancelTimeoutResult.status()).isEqualTo(PaymentResultStatus.UNKNOWN);
        assertThat(cancelTimeoutResult.reconcileState()).isEqualTo(ReconcileState.PENDING_RECONCILE);

        when(client.getPaymentByOrderId(STORE_A_CREDENTIALS, "ORD-TIMEOUT"))
                .thenReturn(doneResponse("pk_to", "ORD-TIMEOUT", 15000L, null, null));
        PaymentExecutionResult reconciled = adapter.reconcileByOrderId(STORE_A_CREDENTIALS, "ORD-TIMEOUT");
        assertThat(reconciled.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(reconciled.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);

        when(client.getPaymentByOrderId(STORE_A_CREDENTIALS, "ORD-MISSING"))
                .thenThrow(new TossPaymentsApiException(HttpStatus.NOT_FOUND, "NOT_FOUND_PAYMENT", "존재하지 않는 결제입니다."));
        PaymentExecutionResult notFound = adapter.reconcileByOrderId(STORE_A_CREDENTIALS, "ORD-MISSING");
        assertThat(notFound.status()).isEqualTo(PaymentResultStatus.NOT_FOUND);
        assertThat(notFound.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
    }

    /**
     * {@code ALREADY_PROCESSED_PAYMENT} 수신 시 주문 번호 조회를 통해 멱등 승인 결과로 복구하는지 검증합니다.
     */
    @Test
    void alreadyProcessedPaymentTriggersIdempotentOrderLookup() {
        when(client.confirm(eq(STORE_A_CREDENTIALS), any(), eq("ORD-DUP")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "ALREADY_PROCESSED_PAYMENT", "이미 처리된 결제"));
        when(client.getPaymentByOrderId(STORE_A_CREDENTIALS, "ORD-DUP"))
                .thenReturn(doneResponse("pk_dup", "ORD-DUP", 15000L, null, null));

        PaymentExecutionResult result = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.TOSSPAY, "pk_dup", "ORD-DUP", 15000L, 15000L)
        );

        assertThat(result.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(result.reconcileState()).isEqualTo(ReconcileState.CONFIRMED);
        assertThat(result.paymentKey()).isEqualTo("pk_dup");
    }

    /**
     * {@code INVALID_BILLING_KEY} 및 {@code DELETED_BILLING_KEY} 수신 시 저장 결제수단 상태를
     * {@code INACTIVE}로 전환하고 {@code DEACTIVATE_PAYMENT_METHOD} 액션을 반환하는지 검증합니다.
     */
    @Test
    void invalidAndDeletedBillingKeyDeactivateSavedPaymentMethod() {
        String encrypted = crypto.encrypt("dead_billing_key");
        repository.save(new SavedPaymentMethod(
                "pm_dead_1",
                "CUST-400",
                TossPaymentsMethodType.QUICK_TRANSFER,
                encrypted,
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));

        when(client.chargeBilling(eq(STORE_A_CREDENTIALS), eq("dead_billing_key"), any(), eq("ORD-DEAD-1")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "INVALID_BILLING_KEY", "유효하지 않은 빌링키"));

        assertThatThrownBy(() -> adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.chargeSaved(
                        TossPaymentsMethodType.QUICK_TRANSFER,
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
                TossPaymentsMethodType.QUICK_TRANSFER,
                crypto.encrypt("deleted_billing_key"),
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));
        when(client.chargeBilling(eq(STORE_A_CREDENTIALS), eq("deleted_billing_key"), any(), eq("ORD-DEAD-2")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "DELETED_BILLING_KEY", "삭제된 빌링키"));

        assertThatThrownBy(() -> adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.chargeSaved(
                        TossPaymentsMethodType.QUICK_TRANSFER,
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

    /**
     * 토스페이먼츠 4xx 비즈니스 에러 코드들이 설계된 {@link PaymentErrorAction}과
     * {@code retryable} 플래그로 정확히 매핑되는지 검증합니다.
     */
    @Test
    void businessErrorCodesMapToExpectedActions() {
        when(client.cancel(eq(STORE_A_CREDENTIALS), eq("pk_old"), any(), eq("CAN-1")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "NOT_CANCELABLE_PAYMENT", "취소 가능 기한 경과"));

        assertThatThrownBy(() -> adapter.cancel(STORE_A_CREDENTIALS, "pk_old", "ORD-OLD", "취소", null, "CAN-1"))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.isRetryable()).isFalse();
                    assertThat(biz.getRecommendedAction()).isEqualTo(PaymentErrorAction.FALLBACK_MANUAL_REFUND);
                });

        when(client.cancel(eq(STORE_A_CREDENTIALS), eq("pk_amt"), any(), eq("CAN-2")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "NOT_CANCELABLE_AMOUNT", "취소 금액 초과"));

        assertThatThrownBy(() -> adapter.cancel(STORE_A_CREDENTIALS, "pk_amt", "ORD-AMT", "취소", 999999L, "CAN-2"))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> assertThat(((PgBusinessException) ex).getRecommendedAction())
                        .isEqualTo(PaymentErrorAction.FALLBACK_MANUAL_REFUND));

        when(client.confirm(eq(STORE_A_CREDENTIALS), any(), eq("ORD-EXP")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.NOT_FOUND, "NOT_FOUND_PAYMENT_SESSION", "만료된 결제 세션"));

        assertThatThrownBy(() -> adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.TOSSPAY, "pk_exp", "ORD-EXP", 10000L, 10000L)
        ))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.isRetryable()).isFalse();
                    assertThat(biz.getRecommendedAction()).isEqualTo(PaymentErrorAction.REINITIATE_PAYMENT);
                });

        when(client.issueBillingKey(eq(STORE_A_CREDENTIALS), any()))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "PROVIDER_ERROR", "은행망 일시 오류"));

        assertThatThrownBy(() -> adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.registerMethodOnly(TossPaymentsMethodType.QUICK_TRANSFER, "auth_err", "CUST-ERR")
        ))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.isRetryable()).isTrue();
                    assertThat(biz.getRecommendedAction()).isEqualTo(PaymentErrorAction.EVALUATE_RETRY);
                });
    }

    /**
     * 빌링키 과금 타임아웃 예외 메시지에 평문 빌링키 URI가 포함된 경우
     * {@code unresolvedReason}에서 {@code /v1/billing/[MASKED]}로 마스킹되는지 검증합니다.
     */
    @Test
    void billingChargeTimeoutMasksBillingKeyInUnresolvedReason() {
        String encrypted = crypto.encrypt("stored_secret_bk_999");
        repository.save(new SavedPaymentMethod(
                "pm_timeout_bk",
                "CUST-TO",
                TossPaymentsMethodType.QUICK_TRANSFER,
                encrypted,
                "20",
                SavedPaymentMethodStatus.ACTIVE,
                OffsetDateTime.now()
        ));

        when(client.chargeBilling(eq(STORE_A_CREDENTIALS), eq("stored_secret_bk_999"), any(), eq("ORD-BK-TO")))
                .thenThrow(new ResourceAccessException(
                        "I/O error on POST request for \"https://api.tosspayments.com/v1/billing/stored_secret_bk_999\": Read timed out"
                ));

        PaymentExecutionResult result = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.chargeSaved(
                        TossPaymentsMethodType.QUICK_TRANSFER,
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

    /**
     * 중복 결제 멱등 조회 결과의 {@code totalAmount}가 원장 기대 금액과 다를 경우
     * {@link PaymentAmountMismatchException}이 발생하는지 검증합니다.
     */
    @Test
    void alreadyProcessedPaymentWithMismatchedTotalAmountThrowsAmountMismatch() {
        when(client.confirm(eq(STORE_A_CREDENTIALS), any(), eq("ORD-DUP-TAMPER")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "ALREADY_PROCESSED_PAYMENT", "이미 처리된 결제"));
        when(client.getPaymentByOrderId(STORE_A_CREDENTIALS, "ORD-DUP-TAMPER"))
                .thenReturn(doneResponse("pk_dup_tamper", "ORD-DUP-TAMPER", 1000L, null, null));

        assertThatThrownBy(() -> adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.TOSSPAY, "pk_dup_tamper", "ORD-DUP-TAMPER", 15000L, 15000L)
        ))
                .isInstanceOf(PaymentAmountMismatchException.class)
                .satisfies(ex -> {
                    PaymentAmountMismatchException mismatch = (PaymentAmountMismatchException) ex;
                    assertThat(mismatch.getExpectedAmount()).isEqualTo(15000L);
                    assertThat(mismatch.getActualAmount()).isEqualTo(1000L);
                });
    }

    /**
     * 멀티 스토어 환경에서 스토어 A와 스토어 B의 {@link PgCredentials}가 각각 정확히 전달되며,
     * {@code ALREADY_PROCESSED_PAYMENT} 발생 시 후속 {@code getPaymentByOrderId} 멱등 조회에도
     * 해당 스토어의 {@link PgCredentials}가 유지되는지 검증합니다.
     */
    @Test
    void multiStoreRoutesCredentialsPerStoreIncludingIdempotentLookup() {
        when(client.confirm(eq(STORE_A_CREDENTIALS), any(), eq("ORD-MULTI-A")))
                .thenReturn(doneResponse("pk_multi_a", "ORD-MULTI-A", 11000L, null, null));

        when(client.confirm(eq(STORE_B_CREDENTIALS), any(), eq("ORD-MULTI-B")))
                .thenThrow(new TossPaymentsApiException(HttpStatus.BAD_REQUEST, "ALREADY_PROCESSED_PAYMENT", "이미 처리된 결제"));
        when(client.getPaymentByOrderId(STORE_B_CREDENTIALS, "ORD-MULTI-B"))
                .thenReturn(doneResponse("pk_multi_b", "ORD-MULTI-B", 22000L, null, null));

        PaymentExecutionResult resultA = adapter.execute(
                STORE_A_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.TOSSPAY, "pk_multi_a", "ORD-MULTI-A", 11000L, 11000L)
        );
        PaymentExecutionResult resultB = adapter.execute(
                STORE_B_CREDENTIALS,
                PaymentIntentCommand.payNow(TossPaymentsMethodType.TOSSPAY, "pk_multi_b", "ORD-MULTI-B", 22000L, 22000L)
        );

        assertThat(resultA.status()).isEqualTo(PaymentResultStatus.APPROVED);
        assertThat(resultB.status()).isEqualTo(PaymentResultStatus.APPROVED);
        verify(client).confirm(STORE_A_CREDENTIALS, new TossPaymentsConfirmRequest("pk_multi_a", "ORD-MULTI-A", 11000L), "ORD-MULTI-A");
        verify(client).confirm(STORE_B_CREDENTIALS, new TossPaymentsConfirmRequest("pk_multi_b", "ORD-MULTI-B", 22000L), "ORD-MULTI-B");
        verify(client).getPaymentByOrderId(STORE_B_CREDENTIALS, "ORD-MULTI-B");
    }

    /**
     * {@code execute}, {@code cancel}, {@code reconcileByOrderId} 호출 시
     * {@code credentials}가 {@code null}이면 PG API를 호출하기 전에 {@link NullPointerException}이
     * 발생하는지 검증합니다.
     */
    @Test
    void nullCredentialsThrowsBeforeCallingClient() {
        PaymentIntentCommand intent = PaymentIntentCommand.payNow(
                TossPaymentsMethodType.TOSSPAY, "pk_null", "ORD-NULL", 10000L, 10000L
        );

        assertThatThrownBy(() -> adapter.execute(null, intent))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> adapter.cancel(null, "pk_null", "ORD-NULL", "취소", null, "REQ-1"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> adapter.reconcileByOrderId(null, "ORD-NULL"))
                .isInstanceOf(NullPointerException.class);

        verifyNoInteractions(client);
    }

    /**
     * 토스페이먼츠 전용 수단({@link TossPaymentsMethodType})이 아닌 타 PG 결제수단 전달 시
     * {@code UNSUPPORTED_PAYMENT_METHOD} 예외가, 빌링키 미지원 수단({@code TOSSPAY})으로
     * 수단 등록 요청 시 {@code UNSUPPORTED_BILLING_METHOD} 예외가 PG 호출 전에 발생하는지 검증합니다.
     */
    @Test
    void unsupportedPaymentMethodAndNonBillingMethodThrowBeforeCallingClient() {
        PaymentMethodType foreignMethod = () -> "OTHER_PG_CARD";
        PaymentIntentCommand foreignIntent = PaymentIntentCommand.payNow(
                foreignMethod, "pk_foreign", "ORD-FOREIGN", 10000L, 10000L
        );

        assertThatThrownBy(() -> adapter.execute(STORE_A_CREDENTIALS, foreignIntent))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.getErrorCode()).isEqualTo("UNSUPPORTED_PAYMENT_METHOD");
                    assertThat(biz.isRetryable()).isFalse();
                });

        PaymentIntentCommand nonBillingIntent = PaymentIntentCommand.registerMethodOnly(
                TossPaymentsMethodType.TOSSPAY, "auth_tosspay", "CUST-1"
        );
        assertThatThrownBy(() -> adapter.execute(STORE_A_CREDENTIALS, nonBillingIntent))
                .isInstanceOf(PgBusinessException.class)
                .satisfies(ex -> {
                    PgBusinessException biz = (PgBusinessException) ex;
                    assertThat(biz.getErrorCode()).isEqualTo("UNSUPPORTED_BILLING_METHOD");
                    assertThat(biz.isRetryable()).isFalse();
                });

        assertThat(TossPaymentsMethodType.TOSSPAY.code()).isEqualTo("TOSSPAY");
        assertThat(TossPaymentsMethodType.TOSSPAY.supportsBilling()).isFalse();
        assertThat(TossPaymentsMethodType.QUICK_TRANSFER.supportsBilling()).isTrue();
        verifyNoInteractions(client);
    }

    /**
     * 테스트용 {@code DONE} 상태 {@link TossPaymentsPaymentResponse} 픽스처를 생성합니다.
     *
     * @param paymentKey PG 결제 키
     * @param orderId 주문 번호
     * @param amount 결제 금액
     * @param easyPay 간편결제 상세(선택)
     * @param transfer 계좌이체 상세(선택)
     * @return 승인 완료 상태의 테스트 응답 객체
     */
    private TossPaymentsPaymentResponse doneResponse(
            String paymentKey,
            String orderId,
            long amount,
            TossPaymentsEasyPayInfo easyPay,
            TossPaymentsTransferInfo transfer
    ) {
        return new TossPaymentsPaymentResponse(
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
