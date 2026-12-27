package com.nebp.pginterface.v2.provider.stripe.client;

import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCancelRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCaptureRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentConfirmRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeRefundCreateRequest;
import org.springframework.util.MultiValueMap;

/**
 * {@link StripePaymentIntentClient}의 불변 요청 {@code record}를 스트라이프 공식
 * {@code application/x-www-form-urlencoded} 브래킷 파라미터 맵으로 변환하는 내부 인코더입니다.
 */
final class StripePaymentIntentFormEncoder {

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private StripePaymentIntentFormEncoder() {
    }

    /**
     * {@link StripePaymentIntentCreateRequest}를 {@code POST /v1/payment_intents} 폼 파라미터로 변환합니다.
     *
     * @param request PaymentIntent 생성 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeCreate(StripePaymentIntentCreateRequest request) {
        return new StripeFormParams()
                .putLong("amount", request.amount())
                .putString("currency", request.currency())
                .putString("customer", request.customer())
                .putString("payment_method", request.paymentMethod())
                .putBoolean("confirm", request.confirm())
                .putBoolean("off_session", request.offSession())
                .putString("capture_method", request.captureMethod())
                .putString("setup_future_usage", request.setupFutureUsage())
                .putString("return_url", request.returnUrl())
                .putString("description", request.description())
                .putString("statement_descriptor", request.statementDescriptor())
                .putString("statement_descriptor_suffix", request.statementDescriptorSuffix())
                .putString("receipt_email", request.receiptEmail())
                .putAutomaticPaymentMethods(request.automaticPaymentMethods())
                .putCardOptions(request.cardOptions())
                .putIndexedList("payment_method_types", request.paymentMethodTypes())
                .putMetadata(request.metadata())
                .build();
    }

    /**
     * {@link StripePaymentIntentConfirmRequest}를 {@code POST /v1/payment_intents/{id}/confirm} 폼 파라미터로 변환합니다.
     *
     * @param request PaymentIntent 확정 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeConfirm(StripePaymentIntentConfirmRequest request) {
        return new StripeFormParams()
                .putString("payment_method", request.paymentMethod())
                .putString("return_url", request.returnUrl())
                .putBoolean("off_session", request.offSession())
                .putString("capture_method", request.captureMethod())
                .putString("setup_future_usage", request.setupFutureUsage())
                .putString("receipt_email", request.receiptEmail())
                .putCardOptions(request.cardOptions())
                .build();
    }

    /**
     * {@link StripePaymentIntentCaptureRequest}를 {@code POST /v1/payment_intents/{id}/capture} 폼 파라미터로 변환합니다.
     *
     * @param request PaymentIntent 매입 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeCapture(StripePaymentIntentCaptureRequest request) {
        return new StripeFormParams()
                .putLong("amount_to_capture", request.amountToCapture())
                .putBoolean("final_capture", request.finalCapture())
                .putString("statement_descriptor", request.statementDescriptor())
                .putString("statement_descriptor_suffix", request.statementDescriptorSuffix())
                .putMetadata(request.metadata())
                .build();
    }

    /**
     * {@link StripePaymentIntentCancelRequest}를 {@code POST /v1/payment_intents/{id}/cancel} 폼 파라미터로 변환합니다.
     *
     * @param request PaymentIntent 취소 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeCancel(StripePaymentIntentCancelRequest request) {
        return new StripeFormParams()
                .putString("cancellation_reason", request.cancellationReason())
                .build();
    }

    /**
     * {@link StripeRefundCreateRequest}를 {@code POST /v1/refunds} 폼 파라미터로 변환합니다.
     *
     * @param request 환불 생성 요청 DTO
     * @return 직렬화용 {@link MultiValueMap}
     */
    static MultiValueMap<String, String> encodeRefund(StripeRefundCreateRequest request) {
        return new StripeFormParams()
                .putString("payment_intent", request.paymentIntent())
                .putString("charge", request.charge())
                .putLong("amount", request.amount())
                .putString("reason", request.reason())
                .putBoolean("refund_application_fee", request.refundApplicationFee())
                .putBoolean("reverse_transfer", request.reverseTransfer())
                .putMetadata(request.metadata())
                .build();
    }
}
