package com.nebp.pginterface.playground.catalog;

import com.nebp.pginterface.playground.catalog.CatalogModels.ApiEndpointSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.DocLinkSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PathParamSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PayloadPresetSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import java.util.List;

/**
 * 체크아웃닷컴(Checkout.com), 오미세(Omise), 스트라이프(Stripe 2026-12-16.endive)
 * 프로바이더의 전체 API 카탈로그와 JSON 에디터 샘플 페이로드를 정의합니다.
 */
final class CheckoutOmiseStripeCatalogs {

    private CheckoutOmiseStripeCatalogs() {
    }

    static PgProviderSpec checkoutCom() {
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "checkoutcom.createSession",
                        "CheckoutComSessionClient",
                        "createSession",
                        "CheckoutComSessionClient#createSession(BearerAuth, CheckoutComSessionCreateRequest, String)",
                        "Flow 결제 세션 생성 (Create Payment Session)",
                        "POST",
                        "/payment-sessions",
                        "프론트엔드 Checkout.com Flow 웹 컴포넌트 마운트에 필요한 payment_session_token·secret을 발급합니다.",
                        "CheckoutComSessionCreateRequest",
                        "CheckoutComSessionResponse",
                        true,
                        false,
                        true,
                        "Cko-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("Checkout.com Flow 가이드", "https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-on-your-website"),
                                new DocLinkSpec("Flow API Reference", "https://api-reference.checkout.com/tag/flow")
                        ),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "Flow 카드 결제 세션 생성",
                                "USD 25.00 Flow 세션 생성 요청",
                                """
                                {
                                  "amount": 2500,
                                  "currency": "USD",
                                  "reference": "ORD-CKO-20261227-01",
                                  "display_name": "EBP Global Store",
                                  "billing": {
                                    "address": {
                                      "country": "US",
                                      "city": "San Francisco",
                                      "zip": "94103"
                                    }
                                  },
                                  "customer": {
                                    "email": "member@example.com",
                                    "name": "Hong Gildong"
                                  },
                                  "3ds": {
                                    "enabled": true
                                  },
                                  "success_url": "https://pay.example.com/cko/success",
                                  "failure_url": "https://pay.example.com/cko/failure"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "checkoutcom.submitSession",
                        "CheckoutComSessionClient",
                        "submitSession",
                        "CheckoutComSessionClient#submitSession(BearerAuth, String, CheckoutComSessionSubmitRequest, String)",
                        "Flow 세션 제출·금액 확정 (Submit Session)",
                        "POST",
                        "/payment-sessions/{id}/submit",
                        "Flow 컴포넌트에서 수집한 session_data를 서버에서 제출하여 승인 결제를 실행합니다.",
                        "CheckoutComSessionSubmitRequest",
                        "CheckoutComSessionSubmitResponse",
                        true,
                        false,
                        true,
                        "Cko-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("sessionId", "세션 ID (ps_...)", "ps_2mMockFlowSession01", false)),
                        List.of(new DocLinkSpec("Flow Submit Session API", "https://api-reference.checkout.com/tag/flow")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "세션 데이터 제출",
                                "session_data는 로그에서 [MASKED] 처리됨",
                                """
                                {
                                  "session_data": "cko_sess_data_mock_secret_01",
                                  "amount": 2500,
                                  "reference": "ORD-CKO-20261227-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "checkoutcom.completeSession",
                        "CheckoutComSessionClient",
                        "completeSession",
                        "CheckoutComSessionClient#completeSession(BearerAuth, CheckoutComSessionCompleteRequest, String)",
                        "사전 세션 없는 원스텝 Flow 결제 (Complete Session)",
                        "POST",
                        "/payment-sessions/complete",
                        "초기 세션 생성 없이 클라이언트에서 수집한 session_data와 금액·통화로 즉시 결제를 완료합니다.",
                        "CheckoutComSessionCompleteRequest",
                        "CheckoutComSessionSubmitResponse",
                        true,
                        false,
                        true,
                        "Cko-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("Complete Payment Session API", "https://api-reference.checkout.com/tag/flow/POST/payment-sessions/complete")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "원스텝 세션 결제 완료",
                                "session_data + 결제 금액·통화 원스텝 제출",
                                """
                                {
                                  "session_data": "cko_sess_data_onestep_01",
                                  "amount": 2500,
                                  "currency": "USD",
                                  "reference": "ORD-CKO-ONESTEP-01",
                                  "billing": {
                                    "address": { "country": "US" }
                                  },
                                  "success_url": "https://pay.example.com/cko/success",
                                  "failure_url": "https://pay.example.com/cko/failure"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "checkoutcom.requestPayment",
                        "CheckoutComPaymentClient",
                        "requestPayment",
                        "CheckoutComPaymentClient#requestPayment(BearerAuth, CheckoutComPaymentRequest, String)",
                        "Unified Payments 승인·정기결제 요청 (Request Payment)",
                        "POST",
                        "/payments",
                        "일회용 토큰(tok_...) CIT 승인 또는 저장 Instrument(src_...) 기반 MIT 정기결제를 요청합니다.",
                        "CheckoutComPaymentRequest",
                        "CheckoutComPaymentResponse",
                        true,
                        false,
                        true,
                        "Cko-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("Checkout.com Payments API", "https://api-reference.checkout.com/tag/payments")),
                        List.of(
                                new PayloadPresetSpec(
                                        "token_cit",
                                        "일회용 토큰 카드 승인 (CIT)",
                                        "프론트엔드 Frames 토큰으로 카드 승인 및 향후 수단 저장 요청",
                                        """
                                        {
                                          "source": {
                                            "type": "token",
                                            "token": "tok_mock_frames_card_01",
                                            "store_for_future_use": true
                                          },
                                          "amount": 2500,
                                          "currency": "USD",
                                          "payment_type": "Regular",
                                          "reference": "ORD-CKO-20261227-01",
                                          "capture": false,
                                          "customer": {
                                            "email": "member@example.com",
                                            "name": "Hong Gildong"
                                          },
                                          "3ds": {
                                            "enabled": true
                                          },
                                          "success_url": "https://pay.example.com/cko/success",
                                          "failure_url": "https://pay.example.com/cko/failure"
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "instrument_mit",
                                        "저장 Instrument 정기 과금 (MIT)",
                                        "저장된 src_... ID와 previous_payment_id로 오프세션 정기 과금",
                                        """
                                        {
                                          "source": {
                                            "type": "id",
                                            "id": "src_mock_saved_instrument_01"
                                          },
                                          "amount": 2500,
                                          "currency": "USD",
                                          "payment_type": "Recurring",
                                          "merchant_initiated": true,
                                          "previous_payment_id": "pay_prev_cit_01",
                                          "reference": "SUB-CKO-20261227-01",
                                          "capture": true
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "checkoutcom.getPayment",
                        "CheckoutComPaymentClient",
                        "getPayment",
                        "CheckoutComPaymentClient#getPayment(BearerAuth, String)",
                        "결제 상세·잔액 단건 조회 (Get Payment)",
                        "GET",
                        "/payments/{id}",
                        "결제 ID(pay_...)로 승인·매입 상태 및 가능 잔액(balances)을 조회합니다.",
                        null,
                        "CheckoutComPaymentResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentId", "결제 ID (pay_...)", "pay_mock_20261227", false)),
                        List.of(new DocLinkSpec("Get Payment Details API", "https://api-reference.checkout.com/tag/payments")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "checkoutcom.getPaymentActions",
                        "CheckoutComPaymentClient",
                        "getPaymentActions",
                        "CheckoutComPaymentClient#getPaymentActions(BearerAuth, String)",
                        "결제 액션 이력 조회 (Get Payment Actions)",
                        "GET",
                        "/payments/{id}/actions",
                        "특정 결제의 전체 승인·매입·취소·환불 액션 배열을 조회합니다.",
                        null,
                        "CheckoutComPaymentActionsResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentId", "결제 ID (pay_...)", "pay_mock_20261227", false)),
                        List.of(new DocLinkSpec("Get Payment Actions 가이드", "https://www.checkout.com/docs/payments/manage-payments/get-payment-actions")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "checkoutcom.capturePayment",
                        "CheckoutComPaymentClient",
                        "capturePayment",
                        "CheckoutComPaymentClient#capturePayment(BearerAuth, String, CheckoutComCaptureRequest, String)",
                        "수동 매입 요청 (Capture Payment)",
                        "POST",
                        "/payments/{id}/captures",
                        "수동 매입 대기 중인 승인 거래를 전액 또는 부분 매입합니다.",
                        "CheckoutComCaptureRequest",
                        "CheckoutComActionAcceptedResponse",
                        true,
                        false,
                        true,
                        "Cko-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentId", "결제 ID (pay_...)", "pay_mock_20261227", false)),
                        List.of(new DocLinkSpec("Capture a Payment 가이드", "https://www.checkout.com/docs/payments/manage-payments/capture-a-payment")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "전액/부분 매입",
                                "Final 매입 요청",
                                """
                                {
                                  "amount": 2500,
                                  "capture_type": "Final",
                                  "reference": "CAP-CKO-20261227-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "checkoutcom.voidPayment",
                        "CheckoutComPaymentClient",
                        "voidPayment",
                        "CheckoutComPaymentClient#voidPayment(BearerAuth, String, CheckoutComVoidRequest, String)",
                        "미매입 승인 취소 (Void Payment)",
                        "POST",
                        "/payments/{id}/voids",
                        "매입 전 승인 잔액을 취소(Void)합니다.",
                        "CheckoutComVoidRequest",
                        "CheckoutComActionAcceptedResponse",
                        true,
                        false,
                        true,
                        "Cko-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentId", "결제 ID (pay_...)", "pay_mock_20261227", false)),
                        List.of(new DocLinkSpec("Void a Payment 가이드", "https://www.checkout.com/docs/payments/manage-payments/void-a-payment")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "전액 승인 취소",
                                "amount 생략 시 잔여 승인액 전액 Void",
                                """
                                {
                                  "reference": "VOID-CKO-20261227-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "checkoutcom.refundPayment",
                        "CheckoutComPaymentClient",
                        "refundPayment",
                        "CheckoutComPaymentClient#refundPayment(BearerAuth, String, CheckoutComRefundRequest, String)",
                        "매입 완료 거래 환불 (Refund Payment)",
                        "POST",
                        "/payments/{id}/refunds",
                        "매입 완료된 결제 건을 전액 또는 부분 환불합니다.",
                        "CheckoutComRefundRequest",
                        "CheckoutComActionAcceptedResponse",
                        true,
                        false,
                        true,
                        "Cko-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentId", "결제 ID (pay_...)", "pay_mock_20261227", false)),
                        List.of(new DocLinkSpec("Refund a Payment 가이드", "https://www.checkout.com/docs/payments/manage-payments/refund-a-payment/refund-a-payment-with-a-reference")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "부분 환불 요청",
                                "USD 10.00 부분 환불",
                                """
                                {
                                  "amount": 1000,
                                  "reference": "REFUND-CKO-20261227-01"
                                }"""
                        ))
                )
        );

        return new PgProviderSpec(
                "checkoutcom",
                "Checkout.com",
                "체크아웃닷컴 (Flow & Payments)",
                "JSON · BearerAuth",
                "Cko-Idempotency-Key 지원",
                "BEARER",
                "Checkout.com Secret Key 또는 OAuth Access Token (BearerAuth)",
                "",
                "",
                "cko_sbox_secret_mockToken2026",
                null,
                null,
                "https://api.sandbox.checkout.com",
                "https://api.checkout.com",
                true,
                "https://api-reference.checkout.com",
                "Flow 결제 세션(CheckoutComSessionClient)과 Unified Payments 승인·MIT·사후관리(CheckoutComPaymentClient) 및 테넌트 서브도메인 URL을 지원합니다.",
                apis
        );
    }

    static PgProviderSpec omise() {
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "omise.createCharge",
                        "OmiseChargeClient",
                        "createCharge",
                        "OmiseChargeClient#createCharge(BasicAuth, OmiseChargeCreateRequest)",
                        "카드 결제 생성 (Create Charge — 토큰 / 저장카드 / 3DS)",
                        "POST",
                        "/charges",
                        "일회용 카드 토큰(tokn_...) 또는 저장된 고객·카드로 승인·3DS 결제를 생성합니다.",
                        "OmiseChargeCreateRequest",
                        "OmiseChargeResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("Omise Charges API", "https://www.omise.co/charges-api")),
                        List.of(
                                new PayloadPresetSpec(
                                        "token_3ds",
                                        "일회용 카드 토큰 3DS 승인",
                                        "tokn_... 토큰은 요청 로그 및 toString()에서 자동 마스킹됨",
                                        """
                                        {
                                          "amount": 100000,
                                          "currency": "THB",
                                          "card": "tokn_test_mockCardToken2026",
                                          "capture": false,
                                          "return_uri": "https://pay.example.com/omise/3ds-return",
                                          "ref_id": "omise-ref-20261227-01"
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "saved_card",
                                        "저장 고객·카드 정기 과금",
                                        "등록된 cust_... 및 card_... 식별자로 즉시 과금",
                                        """
                                        {
                                          "amount": 100000,
                                          "currency": "THB",
                                          "customer": "cust_test_mock_01",
                                          "card": "card_test_mock_01",
                                          "capture": true,
                                          "ref_id": "omise-sub-20261227-01"
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "omise.getCharge",
                        "OmiseChargeClient",
                        "getCharge",
                        "OmiseChargeClient#getCharge(BasicAuth, String)",
                        "결제(Charge) 단건 조회",
                        "GET",
                        "/charges/{id}",
                        "3DS 리다이렉트 복귀 또는 타임아웃 후 chrg_... 식별자로 최신 상태를 조회합니다.",
                        null,
                        "OmiseChargeResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("chargeId", "결제 ID (chrg_...)", "chrg_test_mock_20261227", false)),
                        List.of(new DocLinkSpec("Omise Charges API - Retrieve", "https://www.omise.co/charges-api")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "omise.captureCharge",
                        "OmiseChargeClient",
                        "captureCharge",
                        "OmiseChargeClient#captureCharge(BasicAuth, String, [OmiseChargeCaptureRequest])",
                        "수동 매입 요청 (Capture Charge — 전액/부분)",
                        "POST",
                        "/charges/{id}/capture",
                        "수동 매입 대기 중인 Charge를 전액(빈 본문) 또는 부분 매입(capture_amount 지정)합니다.",
                        "OmiseChargeCaptureRequest",
                        "OmiseChargeResponse",
                        true,
                        true,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("chargeId", "결제 ID (chrg_...)", "chrg_test_mock_20261227", false)),
                        List.of(new DocLinkSpec("Omise Charges API - Capture", "https://www.omise.co/charges-api")),
                        List.of(
                                new PayloadPresetSpec("full", "전액 수동 매입", "요청 본문 비움 시 전액 매입 captureCharge(auth, id) 호출", ""),
                                new PayloadPresetSpec("partial", "부분 수동 매입", "capture_amount 지정 부분 매입", "{\n  \"capture_amount\": 50000\n}")
                        )
                ),
                new ApiEndpointSpec(
                        "omise.reverseCharge",
                        "OmiseChargeClient",
                        "reverseCharge",
                        "OmiseChargeClient#reverseCharge(BasicAuth, String)",
                        "미매입 승인 역거래 취소 (Reverse Charge)",
                        "POST",
                        "/charges/{id}/reverse",
                        "매입 전 승인 상태인 Charge를 즉시 역거래 취소(Reverse)합니다.",
                        null,
                        "OmiseChargeResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("chargeId", "결제 ID (chrg_...)", "chrg_test_mock_20261227", false)),
                        List.of(new DocLinkSpec("Omise Charges API - Reverse", "https://www.omise.co/charges-api")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "omise.createRefund",
                        "OmiseChargeClient",
                        "createRefund",
                        "OmiseChargeClient#createRefund(BasicAuth, String, OmiseRefundCreateRequest)",
                        "환불 생성 (Create Refund)",
                        "POST",
                        "/charges/{id}/refunds",
                        "매입 완료된 Charge에 대해 부분·전액 환불을 생성합니다.",
                        "OmiseRefundCreateRequest",
                        "OmiseRefundResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("chargeId", "결제 ID (chrg_...)", "chrg_test_mock_20261227", false)),
                        List.of(new DocLinkSpec("Omise Refunds API", "https://www.omise.co/refunds-api")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "환불 요청",
                                "THB 200.00 (20000 사탕) 환불 요청",
                                """
                                {
                                  "amount": 20000,
                                  "reason": "customer_cancel",
                                  "ref_id": "omise-rfnd-20261227-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "omise.getRefund",
                        "OmiseChargeClient",
                        "getRefund",
                        "OmiseChargeClient#getRefund(BasicAuth, String, String)",
                        "환불 단건 조회 (Retrieve Refund)",
                        "GET",
                        "/charges/{id}/refunds/{refund_id}",
                        "환불 식별자(rfnd_...)로 환불 처리 상태를 단건 조회합니다.",
                        null,
                        "OmiseRefundResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(
                                new PathParamSpec("chargeId", "결제 ID (chrg_...)", "chrg_test_mock_20261227", false),
                                new PathParamSpec("refundId", "환불 ID (rfnd_...)", "rfnd_test_mock_20261227", false)
                        ),
                        List.of(new DocLinkSpec("Omise Refunds API", "https://www.omise.co/refunds-api")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "omise.createCustomer",
                        "OmiseCustomerClient",
                        "createCustomer",
                        "OmiseCustomerClient#createCustomer(BasicAuth, OmiseCustomerCreateRequest)",
                        "빌링 고객 생성 및 카드 등록 (Create Customer)",
                        "POST",
                        "/customers",
                        "빌링 고객을 생성하면서 선택적으로 일회용 카드 토큰(tokn_...)을 기본 카드로 저장합니다.",
                        "OmiseCustomerCreateRequest",
                        "OmiseCustomerResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("Omise Customers API", "https://www.omise.co/customers-api")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "고객 생성 + 카드 등록",
                                "고객 프로필 및 카드 토큰 부착",
                                """
                                {
                                  "email": "member@example.com",
                                  "description": "EBP Store Member #101",
                                  "card": "tokn_test_mockCardToken2026"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "omise.getCustomer",
                        "OmiseCustomerClient",
                        "getCustomer",
                        "OmiseCustomerClient#getCustomer(BasicAuth, String)",
                        "빌링 고객 및 저장 카드 목록 조회",
                        "GET",
                        "/customers/{id}",
                        "고객 식별자(cust_...)로 기본 카드와 저장된 카드 목록을 조회합니다.",
                        null,
                        "OmiseCustomerResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("customerId", "고객 ID (cust_...)", "cust_test_mock_01", false)),
                        List.of(new DocLinkSpec("Omise Customers API", "https://www.omise.co/customers-api")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "omise.updateCustomer",
                        "OmiseCustomerClient",
                        "updateCustomer",
                        "OmiseCustomerClient#updateCustomer(BasicAuth, String, OmiseCustomerUpdateRequest)",
                        "빌링 고객 수정·신규 카드 추가 (Update Customer)",
                        "PATCH",
                        "/customers/{id}",
                        "고객에게 신규 카드 토큰을 추가 부착하거나 default_card를 변경합니다.",
                        "OmiseCustomerUpdateRequest",
                        "OmiseCustomerResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("customerId", "고객 ID (cust_...)", "cust_test_mock_01", false)),
                        List.of(new DocLinkSpec("Omise Customers API", "https://www.omise.co/customers-api")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "기본 카드 변경 / 프로필 수정",
                                "default_card 변경 요청",
                                """
                                {
                                  "description": "Updated EBP Member",
                                  "default_card": "card_test_mock_01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "omise.deleteCustomer",
                        "OmiseCustomerClient",
                        "deleteCustomer",
                        "OmiseCustomerClient#deleteCustomer(BasicAuth, String)",
                        "빌링 고객 삭제 (Delete Customer)",
                        "DELETE",
                        "/customers/{id}",
                        "빌링 고객 객체와 연결된 저장 카드를 삭제합니다.",
                        null,
                        "OmiseCustomerResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("customerId", "고객 ID (cust_...)", "cust_test_mock_01", false)),
                        List.of(new DocLinkSpec("Omise Customers API", "https://www.omise.co/customers-api")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "omise.getCard",
                        "OmiseCustomerClient",
                        "getCard",
                        "OmiseCustomerClient#getCard(BasicAuth, String, String)",
                        "저장 카드 단건 조회 (Retrieve Card)",
                        "GET",
                        "/customers/{id}/cards/{card_id}",
                        "고객에 저장된 특정 카드(card_...)의 비민감 브랜드·만료일·끝 4자리를 조회합니다.",
                        null,
                        "OmiseCardResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(
                                new PathParamSpec("customerId", "고객 ID (cust_...)", "cust_test_mock_01", false),
                                new PathParamSpec("cardId", "카드 ID (card_...)", "card_test_mock_01", false)
                        ),
                        List.of(new DocLinkSpec("Omise Cards API", "https://www.omise.co/cards-api")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "omise.updateCard",
                        "OmiseCustomerClient",
                        "updateCard",
                        "OmiseCustomerClient#updateCard(BasicAuth, String, String, OmiseCardUpdateRequest)",
                        "저장 카드 만료일·청구지 수정 (Update Card)",
                        "PATCH",
                        "/customers/{id}/cards/{card_id}",
                        "저장된 카드의 만료 월/연도 또는 카드 명의자·우편번호를 갱신합니다.",
                        "OmiseCardUpdateRequest",
                        "OmiseCardResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(
                                new PathParamSpec("customerId", "고객 ID (cust_...)", "cust_test_mock_01", false),
                                new PathParamSpec("cardId", "카드 ID (card_...)", "card_test_mock_01", false)
                        ),
                        List.of(new DocLinkSpec("Omise Cards API", "https://www.omise.co/cards-api")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "만료일 갱신",
                                "저장 카드 유효기간 갱신 요청",
                                """
                                {
                                  "expiration_month": 12,
                                  "expiration_year": 2030,
                                  "name": "HONG GILDONG"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "omise.deleteCard",
                        "OmiseCustomerClient",
                        "deleteCard",
                        "OmiseCustomerClient#deleteCard(BasicAuth, String, String)",
                        "저장 카드 삭제·해지 (Destroy Card)",
                        "DELETE",
                        "/customers/{id}/cards/{card_id}",
                        "고객에 저장된 특정 카드를 영구 삭제합니다.",
                        null,
                        "OmiseCardResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(
                                new PathParamSpec("customerId", "고객 ID (cust_...)", "cust_test_mock_01", false),
                                new PathParamSpec("cardId", "카드 ID (card_...)", "card_test_mock_01", false)
                        ),
                        List.of(new DocLinkSpec("Omise Cards API", "https://www.omise.co/cards-api")),
                        List.of()
                )
        );

        return new PgProviderSpec(
                "omise",
                "Omise",
                "오미세 (Card & Billing)",
                "JSON · Omise-Version",
                "Omise-Version: 2019-05-29",
                "BASIC_SECRET_ONLY",
                "Omise Secret Key (skey_test_... / skey_live_..., password 빈 문자열 BasicAuth)",
                "skey_test_mockOmiseStore01",
                "",
                "",
                null,
                null,
                "https://api.omise.co",
                "https://api.omise.co",
                false,
                "https://www.omise.co/api-reference",
                "Omise-Version: 2019-05-29 고정 헤더 기반 카드 승인·3DS·매입·역거래·환불(OmiseChargeClient)과 빌링 고객·저장 카드 관리(OmiseCustomerClient)를 지원합니다.",
                apis
        );
    }

    static PgProviderSpec stripe() {
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "stripe.createPaymentIntent",
                        "StripePaymentIntentClient",
                        "createPaymentIntent",
                        "StripePaymentIntentClient#createPaymentIntent(HttpAuth, StripePaymentIntentCreateRequest, String)",
                        "PaymentIntent 생성 (Payment Element / CIT / MIT)",
                        "POST",
                        "/v1/payment_intents",
                        "JSON 에디터의 record DTO를 중첩 브래킷 application/x-www-form-urlencoded 본문으로 인코딩해 PaymentIntent를 생성합니다.",
                        "StripePaymentIntentCreateRequest",
                        "StripePaymentIntentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("Create a PaymentIntent API", "https://docs.stripe.com/api/payment_intents/create"),
                                new DocLinkSpec("Stripe API Versioning (2026-12-16.endive)", "https://docs.stripe.com/api/versioning")
                        ),
                        List.of(
                                new PayloadPresetSpec(
                                        "payment_element",
                                        "Payment Element 인텐트 생성 + 수단 저장",
                                        "automatic_payment_methods[enabled]=true 및 setup_future_usage=off_session",
                                        """
                                        {
                                          "amount": 2500,
                                          "currency": "usd",
                                          "customer": "cus_MockCustomer01",
                                          "setupFutureUsage": "off_session",
                                          "automaticPaymentMethods": {
                                            "enabled": true
                                          },
                                          "metadata": {
                                            "order_id": "ORD-STRIPE-20261227-01",
                                            "store_id": "STORE-US-01"
                                          }
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "cit_confirm",
                                        "서버 측 CIT 즉시 확정 + 수동 매입 + 3DS",
                                        "confirm=true, captureMethod=manual 및 payment_method_options[card][request_three_d_secure]=any",
                                        """
                                        {
                                          "amount": 5000,
                                          "currency": "usd",
                                          "customer": "cus_MockCustomer01",
                                          "paymentMethod": "pm_1QxVisa4242",
                                          "confirm": true,
                                          "captureMethod": "manual",
                                          "returnUrl": "https://pay.example.com/stripe/return",
                                          "cardOptions": {
                                            "request_three_d_secure": "any"
                                          },
                                          "paymentMethodTypes": ["card"],
                                          "metadata": {
                                            "order_id": "ORD-STRIPE-CIT-02"
                                          }
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "mit_off_session",
                                        "오프세션 정기 과금 (MIT)",
                                        "저장된 customer + paymentMethod로 confirm=true, off_session=true 과금",
                                        """
                                        {
                                          "amount": 2500,
                                          "currency": "usd",
                                          "customer": "cus_MockCustomer01",
                                          "paymentMethod": "pm_1QxVisa4242",
                                          "confirm": true,
                                          "offSession": true,
                                          "metadata": {
                                            "subscription_cycle": "2026-12"
                                          }
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "stripe.confirmPaymentIntent",
                        "StripePaymentIntentClient",
                        "confirmPaymentIntent",
                        "StripePaymentIntentClient#confirmPaymentIntent(HttpAuth, String, StripePaymentIntentConfirmRequest, String)",
                        "PaymentIntent 승인 확정 (Confirm PaymentIntent)",
                        "POST",
                        "/v1/payment_intents/{id}/confirm",
                        "미확정 PaymentIntent에 결제수단·3DS 옵션을 지정하여 승인을 확정합니다.",
                        "StripePaymentIntentConfirmRequest",
                        "StripePaymentIntentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentIntentId", "PaymentIntent ID (pi_...)", "pi_3QxMockIntent01", false)),
                        List.of(new DocLinkSpec("Confirm a PaymentIntent API", "https://docs.stripe.com/api/payment_intents/confirm")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "결제수단 지정 승인 확정",
                                "payment_method 및 return_url 전달",
                                """
                                {
                                  "paymentMethod": "pm_1QxVisa4242",
                                  "returnUrl": "https://pay.example.com/stripe/return",
                                  "cardOptions": {
                                    "request_three_d_secure": "automatic"
                                  }
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "stripe.capturePaymentIntent",
                        "StripePaymentIntentClient",
                        "capturePaymentIntent",
                        "StripePaymentIntentClient#capturePaymentIntent(HttpAuth, String, StripePaymentIntentCaptureRequest, String)",
                        "PaymentIntent 수동 매입 (Capture PaymentIntent)",
                        "POST",
                        "/v1/payment_intents/{id}/capture",
                        "requires_capture 상태의 PaymentIntent를 전액 또는 부분 매입합니다.",
                        "StripePaymentIntentCaptureRequest",
                        "StripePaymentIntentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentIntentId", "PaymentIntent ID (pi_...)", "pi_3QxMockIntent01", false)),
                        List.of(new DocLinkSpec("Capture a PaymentIntent API", "https://docs.stripe.com/api/payment_intents/capture")),
                        List.of(
                                new PayloadPresetSpec("full", "전액 매입", "빈 JSON 객체 전달 시 잔여 승인액 전액 매입", "{}"),
                                new PayloadPresetSpec("partial", "부분 매입", "amountToCapture 지정 부분 매입", "{\n  \"amountToCapture\": 1500,\n  \"finalCapture\": true\n}")
                        )
                ),
                new ApiEndpointSpec(
                        "stripe.cancelPaymentIntent",
                        "StripePaymentIntentClient",
                        "cancelPaymentIntent",
                        "StripePaymentIntentClient#cancelPaymentIntent(HttpAuth, String, StripePaymentIntentCancelRequest, String)",
                        "PaymentIntent 취소 (Cancel PaymentIntent)",
                        "POST",
                        "/v1/payment_intents/{id}/cancel",
                        "미완료 또는 requires_capture 상태인 PaymentIntent를 취소합니다.",
                        "StripePaymentIntentCancelRequest",
                        "StripePaymentIntentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentIntentId", "PaymentIntent ID (pi_...)", "pi_3QxMockIntent01", false)),
                        List.of(new DocLinkSpec("Cancel a PaymentIntent API", "https://docs.stripe.com/api/payment_intents/cancel")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "고객 요청 취소",
                                "cancellationReason 지정 취소",
                                """
                                {
                                  "cancellationReason": "requested_by_customer"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "stripe.getPaymentIntent",
                        "StripePaymentIntentClient",
                        "getPaymentIntent",
                        "StripePaymentIntentClient#getPaymentIntent(HttpAuth, String)",
                        "PaymentIntent 단건 조회 (Retrieve PaymentIntent)",
                        "GET",
                        "/v1/payment_intents/{id}",
                        "3DS 인증 복귀 또는 대사 시 PaymentIntent의 최신 status·next_action·last_payment_error를 조회합니다.",
                        null,
                        "StripePaymentIntentResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentIntentId", "PaymentIntent ID (pi_...)", "pi_3QxMockIntent01", false)),
                        List.of(new DocLinkSpec("Retrieve a PaymentIntent API", "https://docs.stripe.com/api/payment_intents/retrieve")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "stripe.createRefund",
                        "StripePaymentIntentClient",
                        "createRefund",
                        "StripePaymentIntentClient#createRefund(HttpAuth, StripeRefundCreateRequest, String)",
                        "환불 생성 (Create Refund)",
                        "POST",
                        "/v1/refunds",
                        "매입 완료된 PaymentIntent(또는 Charge)에 대해 전액·부분 환불을 생성합니다.",
                        "StripeRefundCreateRequest",
                        "StripeRefundResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("Create a Refund API", "https://docs.stripe.com/api/refunds/create")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "부분 환불 생성",
                                "USD 15.00 부분 환불 요청",
                                """
                                {
                                  "paymentIntent": "pi_3QxMockIntent01",
                                  "amount": 1500,
                                  "reason": "requested_by_customer",
                                  "metadata": {
                                    "refund_order_id": "RF-STRIPE-01"
                                  }
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "stripe.getRefund",
                        "StripePaymentIntentClient",
                        "getRefund",
                        "StripePaymentIntentClient#getRefund(HttpAuth, String)",
                        "환불 단건 조회 (Retrieve Refund)",
                        "GET",
                        "/v1/refunds/{id}",
                        "환불 ID(re_...)로 환불 처리 상태를 조회합니다.",
                        null,
                        "StripeRefundResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("refundId", "Refund ID (re_...)", "re_3QxMockRefund01", false)),
                        List.of(new DocLinkSpec("Retrieve a Refund API", "https://docs.stripe.com/api/refunds/retrieve")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "stripe.createSetupIntent",
                        "StripePaymentMethodClient",
                        "createSetupIntent",
                        "StripePaymentMethodClient#createSetupIntent(HttpAuth, StripeSetupIntentCreateRequest, String)",
                        "비과금 수단 등록 SetupIntent 생성",
                        "POST",
                        "/v1/setup_intents",
                        "즉시 결제 없이 향후 오프세션 정기 과금용 결제수단을 등록·3DS 인증하기 위한 SetupIntent를 생성합니다.",
                        "StripeSetupIntentCreateRequest",
                        "StripeSetupIntentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("Create a SetupIntent API", "https://docs.stripe.com/api/setup_intents/create")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "오프세션 SetupIntent 생성",
                                "고객 수단 등록용 SetupIntent",
                                """
                                {
                                  "customer": "cus_MockCustomer01",
                                  "usage": "off_session",
                                  "automaticPaymentMethods": {
                                    "enabled": true
                                  },
                                  "metadata": {
                                    "member_id": "M-20261227"
                                  }
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "stripe.getSetupIntent",
                        "StripePaymentMethodClient",
                        "getSetupIntent",
                        "StripePaymentMethodClient#getSetupIntent(HttpAuth, String)",
                        "SetupIntent 단건 조회 (Retrieve SetupIntent)",
                        "GET",
                        "/v1/setup_intents/{id}",
                        "SetupIntent ID(seti_...)로 등록 완료 상태와 연결된 payment_method를 조회합니다.",
                        null,
                        "StripeSetupIntentResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("setupIntentId", "SetupIntent ID (seti_...)", "seti_1QxMockSetup01", false)),
                        List.of(new DocLinkSpec("Retrieve a SetupIntent API", "https://docs.stripe.com/api/setup_intents/retrieve")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "stripe.createCustomer",
                        "StripePaymentMethodClient",
                        "createCustomer",
                        "StripePaymentMethodClient#createCustomer(HttpAuth, StripeCustomerCreateRequest, String)",
                        "빌링 고객 생성 (Create Customer)",
                        "POST",
                        "/v1/customers",
                        "저장 결제수단 및 정기 과금의 주체가 되는 Stripe Customer 객체를 생성합니다.",
                        "StripeCustomerCreateRequest",
                        "StripeCustomerResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("Create a Customer API", "https://docs.stripe.com/api/customers/create")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "빌링 고객 생성",
                                "invoice_settings[default_payment_method] 및 address 브래킷 인코딩 포함",
                                """
                                {
                                  "email": "member@example.com",
                                  "name": "Hong Gildong",
                                  "defaultPaymentMethod": "pm_1QxVisa4242",
                                  "address": {
                                    "country": "US",
                                    "city": "San Francisco",
                                    "postal_code": "94103"
                                  },
                                  "metadata": {
                                    "member_id": "M-20261227"
                                  }
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "stripe.getCustomer",
                        "StripePaymentMethodClient",
                        "getCustomer",
                        "StripePaymentMethodClient#getCustomer(HttpAuth, String)",
                        "빌링 고객 단건 조회 (Retrieve Customer)",
                        "GET",
                        "/v1/customers/{id}",
                        "고객 ID(cus_...)로 프로필과 기본 결제수단 설정을 조회합니다.",
                        null,
                        "StripeCustomerResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("customerId", "Customer ID (cus_...)", "cus_MockCustomer01", false)),
                        List.of(new DocLinkSpec("Retrieve a Customer API", "https://docs.stripe.com/api/customers/retrieve")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "stripe.getPaymentMethod",
                        "StripePaymentMethodClient",
                        "getPaymentMethod",
                        "StripePaymentMethodClient#getPaymentMethod(HttpAuth, String)",
                        "결제수단 단건 조회 (Retrieve PaymentMethod)",
                        "GET",
                        "/v1/payment_methods/{id}",
                        "저장된 PaymentMethod(pm_...)의 카드 브랜드·끝 4자리·만료일·CVC 검증 결과를 조회합니다.",
                        null,
                        "StripePaymentMethodResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentMethodId", "PaymentMethod ID (pm_...)", "pm_1QxVisa4242", false)),
                        List.of(new DocLinkSpec("Retrieve a PaymentMethod API", "https://docs.stripe.com/api/payment_methods/retrieve")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "stripe.attachPaymentMethod",
                        "StripePaymentMethodClient",
                        "attachPaymentMethod",
                        "StripePaymentMethodClient#attachPaymentMethod(HttpAuth, String, StripePaymentMethodAttachRequest, String)",
                        "결제수단 고객 연결 (Attach PaymentMethod)",
                        "POST",
                        "/v1/payment_methods/{id}/attach",
                        "PaymentMethod(pm_...)를 지정한 고객(cus_...)에게 연결합니다.",
                        "StripePaymentMethodAttachRequest",
                        "StripePaymentMethodResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentMethodId", "PaymentMethod ID (pm_...)", "pm_1QxVisa4242", false)),
                        List.of(new DocLinkSpec("Attach a PaymentMethod API", "https://docs.stripe.com/api/payment_methods/attach")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "고객 연결 요청",
                                "customer 필드 폼 인코딩 전송",
                                """
                                {
                                  "customer": "cus_MockCustomer01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "stripe.detachPaymentMethod",
                        "StripePaymentMethodClient",
                        "detachPaymentMethod",
                        "StripePaymentMethodClient#detachPaymentMethod(HttpAuth, String, String)",
                        "결제수단 고객 분리·해지 (Detach PaymentMethod)",
                        "POST",
                        "/v1/payment_methods/{id}/detach",
                        "고객에게 연결된 PaymentMethod를 영구 분리(비활성화)합니다.",
                        null,
                        "StripePaymentMethodResponse",
                        false,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentMethodId", "PaymentMethod ID (pm_...)", "pm_1QxVisa4242", false)),
                        List.of(new DocLinkSpec("Detach a PaymentMethod API", "https://docs.stripe.com/api/payment_methods/detach")),
                        List.of()
                )
        );

        return new PgProviderSpec(
                "stripe",
                "Stripe",
                "스트라이프 (PaymentIntents)",
                "Form-UrlEncoded → JSON",
                "Stripe-Version: 2026-12-16.endive",
                "BEARER_WITH_CONNECT",
                "Stripe Secret Key (BearerAuth) + 선택적 Connect Stripe-Account 헤더",
                "",
                "",
                "sk_" + "test_mockStripeStore01",
                "Stripe-Account",
                "선택: Connect 하위 계정 (예: acct_1ConnectStore)",
                "https://api.stripe.com",
                "https://api.stripe.com",
                false,
                "https://docs.stripe.com/api",
                "최신 GA 2026-12-16.endive 버전 기반으로 record DTO를 중첩 브래킷 Form-UrlEncoded로 전송하고 JSON 응답을 역직렬화합니다.",
                apis
        );
    }
}
