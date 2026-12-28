package com.nebp.pginterface.playground.catalog;

import com.nebp.pginterface.playground.catalog.CatalogModels.ApiEndpointSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.DocLinkSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PathParamSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PayloadPresetSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import java.util.List;

/**
 * 토스페이먼츠(TossPayments), 월드페이 엑세스(Worldpay Access 2024-06-01), 월드페이 WPG(XML Direct)
 * 프로바이더의 전체 API 카탈로그와 JSON 에디터 샘플 페이로드를 정의합니다.
 */
final class TossAndWorldpayCatalogs {

    private TossAndWorldpayCatalogs() {
    }

    static PgProviderSpec tossPayments() {
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "tosspayments.confirm",
                        "TossPaymentsPaymentClient",
                        "confirm",
                        "TossPaymentsPaymentClient#confirm(BasicAuth, TossPaymentsConfirmRequest, String)",
                        "결제 승인 확정 (Confirm Payment)",
                        "POST",
                        "/v1/payments/confirm",
                        "결제창 인증 완료 후 전달받은 paymentKey·orderId·amount로 최종 결제를 승인 확정합니다.",
                        "TossPaymentsConfirmRequest",
                        "TossPaymentsPaymentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("토스페이먼츠 결제 승인 API", "https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8"),
                                new DocLinkSpec("멱등성 키 가이드", "https://docs.tosspayments.com/blog/what-is-idempotency")
                        ),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "일반 결제 승인",
                                "카드·간편결제·계좌이체 공통 승인 확정 요청",
                                """
                                {
                                  "paymentKey": "tgen_20261227_sample001",
                                  "orderId": "ORD-TOSS-20261227-01",
                                  "amount": 15000
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "tosspayments.cancel",
                        "TossPaymentsPaymentClient",
                        "cancel",
                        "TossPaymentsPaymentClient#cancel(BasicAuth, String, TossPaymentsCancelRequest, String)",
                        "결제 전액·부분 취소 (Cancel Payment)",
                        "POST",
                        "/v1/payments/{paymentKey}/cancel",
                        "승인 완료된 결제를 전액(cancelAmount 생략) 또는 부분 취소합니다.",
                        "TossPaymentsCancelRequest",
                        "TossPaymentsPaymentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentKey", "결제 키 (paymentKey)", "tgen_20261227_sample001", false)),
                        List.of(new DocLinkSpec("토스페이먼츠 결제 취소 API", "https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%B7%A8%EC%86%8C")),
                        List.of(
                                new PayloadPresetSpec(
                                        "full",
                                        "전액 취소",
                                        "cancelAmount를 생략하여 잔여 금액 전액을 취소",
                                        """
                                        {
                                          "cancelReason": "고객 단순 변심"
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "partial",
                                        "부분 취소",
                                        "일부 금액(5,000원)만 부분 취소",
                                        """
                                        {
                                          "cancelReason": "부분 상품 품절 취소",
                                          "cancelAmount": 5000,
                                          "currency": "KRW"
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "tosspayments.getByPaymentKey",
                        "TossPaymentsPaymentClient",
                        "getPaymentByPaymentKey",
                        "TossPaymentsPaymentClient#getPaymentByPaymentKey(BasicAuth, String)",
                        "paymentKey 기반 결제 단건 조회",
                        "GET",
                        "/v1/payments/{paymentKey}",
                        "토스페이먼츠 결제 키(paymentKey)로 현재 승인·취소 상태 및 거래 상세를 조회합니다.",
                        null,
                        "TossPaymentsPaymentResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentKey", "결제 키 (paymentKey)", "tgen_20261227_sample001", false)),
                        List.of(new DocLinkSpec("paymentKey로 결제 조회 API", "https://docs.tosspayments.com/reference#paymentkey%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "tosspayments.getByOrderId",
                        "TossPaymentsPaymentClient",
                        "getPaymentByOrderId",
                        "TossPaymentsPaymentClient#getPaymentByOrderId(BasicAuth, String)",
                        "orderId 기반 결제 단건 조회 (대사)",
                        "GET",
                        "/v1/payments/orders/{orderId}",
                        "가맹점 주문번호(orderId)로 결제 결과를 조회하여 타임아웃(UNKNOWN)·중복 승인 대사에 활용합니다.",
                        null,
                        "TossPaymentsPaymentResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("orderId", "주문 번호 (orderId)", "ORD-TOSS-20261227-01", false)),
                        List.of(new DocLinkSpec("orderId로 결제 조회 API", "https://docs.tosspayments.com/reference#orderid%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "tosspayments.issueBillingKey",
                        "TossPaymentsBillingClient",
                        "issueBillingKey",
                        "TossPaymentsBillingClient#issueBillingKey(BasicAuth, TossPaymentsBillingIssueRequest, String)",
                        "자동결제 빌링키 발급 (Issue BillingKey)",
                        "POST",
                        "/v1/billing/authorizations/issue",
                        "카드 등록 인증 후 발급된 일회용 authKey와 customerKey로 정기결제용 billingKey를 발급받습니다.",
                        "TossPaymentsBillingIssueRequest",
                        "TossPaymentsBillingIssueResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("authKey로 카드 빌링키 발급 API", "https://docs.tosspayments.com/reference#authkey%EB%A1%9C-%EC%B9%B4%EB%93%9C-%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EB%B9%8C%EB%A7%81%ED%82%A4-%EB%B0%9C%EA%B8%89-%EC%9A%94%EC%B2%AD")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "빌링키 발급 요청",
                                "authKey 및 customerKey는 로그·toString()에서 자동 마스킹됨",
                                """
                                {
                                  "authKey": "bln_auth_mock_secret_20261227",
                                  "customerKey": "CUST-20261227-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "tosspayments.chargeBilling",
                        "TossPaymentsBillingClient",
                        "chargeBilling",
                        "TossPaymentsBillingClient#chargeBilling(BasicAuth, String, TossPaymentsBillingChargeRequest, String)",
                        "빌링키 자동결제 승인 (Charge Billing)",
                        "POST",
                        "/v1/billing/{billingKey}",
                        "발급된 billingKey(URI 로그에서 /v1/billing/[MASKED]로 마스킹)로 정기·자동결제 과금을 실행합니다.",
                        "TossPaymentsBillingChargeRequest",
                        "TossPaymentsPaymentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("billingKey", "빌링키 (billingKey)", "bill_mock_20261227_key01", false)),
                        List.of(new DocLinkSpec("카드 자동결제 승인 API", "https://docs.tosspayments.com/reference#%EC%B9%B4%EB%93%9C-%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8-%EC%9A%94%EC%B2%AD")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "정기 구독 과금",
                                "저장된 빌링키와 일치하는 customerKey로 과금 실행",
                                """
                                {
                                  "customerKey": "CUST-20261227-01",
                                  "amount": 15000,
                                  "orderId": "ORD-BILL-20261227-01",
                                  "orderName": "EBP 프리미엄 구독 정기결제",
                                  "customerEmail": "member@example.com",
                                  "customerName": "홍길동",
                                  "cardInstallmentPlan": 0
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "tosspayments.deleteBillingKey",
                        "TossPaymentsBillingClient",
                        "deleteBillingKey",
                        "TossPaymentsBillingClient#deleteBillingKey(BasicAuth, String)",
                        "빌링키 삭제·해지 (Delete BillingKey)",
                        "DELETE",
                        "/v1/billing/{billingKey}",
                        "더 이상 사용하지 않는 빌링키를 폐기하여 후속 과금을 차단합니다.",
                        null,
                        "TossPaymentsBillingDeleteResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("billingKey", "빌링키 (billingKey)", "bill_mock_20261227_key01", false)),
                        List.of(new DocLinkSpec("빌링키 삭제 API", "https://docs.tosspayments.com/reference#billingkey-%EC%82%AD%EC%A0%9C")),
                        List.of()
                )
        );

        return new PgProviderSpec(
                "tosspayments",
                "TossPayments",
                "토스페이먼츠",
                "JSON · BasicAuth",
                "Idempotency-Key 지원",
                "BASIC_SECRET_ONLY",
                "토스페이먼츠 시크릿 키(username=secretKey, password 빈 문자열 BasicAuth)",
                "test_gsk_docs_mockTossKey2026",
                "",
                "",
                null,
                null,
                "https://api.tosspayments.com",
                "https://api.tosspayments.com",
                false,
                "https://docs.tosspayments.com/reference",
                "일반 결제 승인·취소·조회(TossPaymentsPaymentClient)와 자동결제 빌링키 발급·과금·삭제(TossPaymentsBillingClient)를 지원합니다.",
                apis
        );
    }

    static PgProviderSpec worldpayAccess() {
        String sampleBase = "https://try.access.worldpay.com/api/payments/eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9";
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "worldpayaccess.createPayment",
                        "WorldpayAccessPaymentClient",
                        "createPayment",
                        "WorldpayAccessPaymentClient#createPayment(BasicAuth, WorldpayAccessPaymentRequest)",
                        "카드 승인 및 Integrated 3DS 시작 (Create Payment)",
                        "POST",
                        "/api/payments",
                        "WP-Api-Version: 2024-06-01 기반 카드 결제 승인, 토큰 생성 또는 저장 토큰 CIT/MIT 결제를 요청합니다.",
                        "WorldpayAccessPaymentRequest",
                        "WorldpayAccessPaymentResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("Worldpay Access Payments API", "https://docs.worldpay.com/access/products/payments/openapi/payment/payment"),
                                new DocLinkSpec("Integrated 3DS 가이드", "https://docs.worldpay.com/access/products/payments/enable-features/3ds-authentication/integrated-3ds")
                        ),
                        List.of(
                                new PayloadPresetSpec(
                                        "card_3ds",
                                        "Access Checkout 세션 + Integrated 3DS",
                                        "프론트엔드 sessionHref 토큰으로 3DS 인증 및 토큰 생성을 함께 요청",
                                        """
                                        {
                                          "transactionReference": "WP-TX-20261227-01",
                                          "merchant": {
                                            "entity": "default"
                                          },
                                          "instruction": {
                                            "method": "card",
                                            "paymentInstrument": {
                                              "type": "checkout",
                                              "cardHolderName": "Hong Gildong",
                                              "sessionHref": "https://try.access.worldpay.com/sessions/sess_mock_20261227"
                                            },
                                            "narrative": {
                                              "line1": "EBP GLOBAL STORE"
                                            },
                                            "value": {
                                              "currency": "GBP",
                                              "amount": 2500
                                            },
                                            "autoSettlement": {
                                              "enabled": false
                                            },
                                            "threeDS": {
                                              "type": "integrated",
                                              "mode": "always",
                                              "challenge": {
                                                "returnUrl": "https://pay.example.com/worldpay/3ds-return",
                                                "windowSize": "390x400",
                                                "preference": "noPreference"
                                              },
                                              "deviceData": {
                                                "acceptHeader": "text/html,application/xhtml+xml",
                                                "userAgentHeader": "Mozilla/5.0",
                                                "browserLanguage": "ko-KR",
                                                "browserJavascriptEnabled": true,
                                                "channel": "browser"
                                              }
                                            },
                                            "tokenCreation": {
                                              "type": "worldpay",
                                              "description": "EBP Subscription Card"
                                            },
                                            "customerAgreement": {
                                              "type": "subscription",
                                              "storedCardUsage": "first"
                                            }
                                          }
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "token_mit",
                                        "저장 토큰 정기 과금 (MIT)",
                                        "발급된 Worldpay 토큰 href로 오프세션 후속 정기결제 실행",
                                        """
                                        {
                                          "transactionReference": "WP-MIT-20261227-02",
                                          "merchant": {
                                            "entity": "default"
                                          },
                                          "instruction": {
                                            "method": "card",
                                            "paymentInstrument": {
                                              "type": "token",
                                              "href": "https://try.access.worldpay.com/tokens/tok_mock_saved_card_01"
                                            },
                                            "narrative": {
                                              "line1": "EBP SUBSCRIPTION"
                                            },
                                            "value": {
                                              "currency": "GBP",
                                              "amount": 2500
                                            },
                                            "autoSettlement": {
                                              "enabled": true
                                            },
                                            "customerAgreement": {
                                              "type": "subscription",
                                              "storedCardUsage": "subsequent",
                                              "schemeReference": "458912349876543"
                                            }
                                          }
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.supply3dsDeviceData",
                        "WorldpayAccessPaymentClient",
                        "supply3dsDeviceData",
                        "WorldpayAccessPaymentClient#supply3dsDeviceData(BasicAuth, String, WorldpayAccessThreeDsDeviceDataRequest)",
                        "3DS DDC 디바이스 데이터 제출 (Supply 3DS Device Data)",
                        "POST",
                        "{supply3dsDeviceDataHref}",
                        "_actions.supply3dsDeviceData.href 원문 링크로 DDC collectionReference를 제출합니다.",
                        "WorldpayAccessThreeDsDeviceDataRequest",
                        "WorldpayAccessPaymentResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("supply3dsDeviceDataHref", "HATEOAS 액션 URL (supply3dsDeviceData.href)", sampleBase + "/3dsDeviceData", true)),
                        List.of(new DocLinkSpec("Worldpay Access 3DS Actions API", "https://docs.worldpay.com/access/products/payments/openapi/3ds-actions")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "DDC 참조 번호 제출",
                                "Cardinal DDC iframe 수집 완료 후 전달받은 세션 참조 ID",
                                """
                                {
                                  "collectionReference": "ddc-session-ref-20261227"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.complete3dsChallenge",
                        "WorldpayAccessPaymentClient",
                        "complete3dsChallenge",
                        "WorldpayAccessPaymentClient#complete3dsChallenge(BasicAuth, String)",
                        "3DS 챌린지 인증 완료 확정 (Complete 3DS Challenge)",
                        "POST",
                        "{complete3dsChallengeHref}",
                        "고객이 3DS Challenge 인증을 마친 뒤 _actions.complete3dsChallenge.href로 최종 승인을 확정합니다.",
                        null,
                        "WorldpayAccessPaymentResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("complete3dsChallengeHref", "HATEOAS 액션 URL (complete3dsChallenge.href)", sampleBase + "/3dsChallenges", true)),
                        List.of(new DocLinkSpec("Worldpay Access 3DS Actions API", "https://docs.worldpay.com/access/products/payments/openapi/3ds-actions")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.queryPayment",
                        "WorldpayAccessManagementClient",
                        "queryPayment",
                        "WorldpayAccessManagementClient#queryPayment(BasicAuth, String)",
                        "HATEOAS 결제 상태 조회 (Query Payment)",
                        "GET",
                        "{selfHref}",
                        "_links.self.href 원문 링크를 재인코딩 없이 호출하여 현재 결제 상태와 가능한 후속 _actions를 조회합니다.",
                        null,
                        "WorldpayAccessQueryResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("selfHref", "HATEOAS 조회 URL (_links.self.href)", sampleBase, true)),
                        List.of(new DocLinkSpec("Manage Payments - Query", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.settle",
                        "WorldpayAccessManagementClient",
                        "settle",
                        "WorldpayAccessManagementClient#settle(BasicAuth, String)",
                        "전액 매입 요청 (Settle Payment)",
                        "POST",
                        "{settleHref}",
                        "_actions.settlePayment.href 링크로 승인된 금액 전액 매입을 요청합니다.",
                        null,
                        "WorldpayAccessManagementResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("settleHref", "HATEOAS 매입 URL (settlePayment.href)", sampleBase + "/settlements", true)),
                        List.of(new DocLinkSpec("Manage Payments - Settle", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments/settle")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.partialSettle",
                        "WorldpayAccessManagementClient",
                        "partialSettle",
                        "WorldpayAccessManagementClient#partialSettle(BasicAuth, String, WorldpayAccessPartialSettleRequest)",
                        "부분 매입 요청 (Partial Settle)",
                        "POST",
                        "{partialSettleHref}",
                        "_actions.partiallySettlePayment.href 링크로 승인 금액 중 일부만 부분 매입합니다.",
                        "WorldpayAccessPartialSettleRequest",
                        "WorldpayAccessManagementResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("partialSettleHref", "HATEOAS 부분 매입 URL", sampleBase + "/partialSettlements", true)),
                        List.of(new DocLinkSpec("Manage Payments API", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "부분 매입 요청",
                                "GBP 10.00 부분 매입 및 참조 번호 지정",
                                """
                                {
                                  "value": {
                                    "currency": "GBP",
                                    "amount": 1000
                                  },
                                  "reference": "SETTLE-PART-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.cancel",
                        "WorldpayAccessManagementClient",
                        "cancel",
                        "WorldpayAccessManagementClient#cancel(BasicAuth, String, [WorldpayAccessCancelRequest])",
                        "미매입 승인 전액 취소 (Cancel Payment)",
                        "POST",
                        "{cancelHref}",
                        "_actions.cancelPayment.href 링크로 미매입 승인 거래를 전액 취소합니다(본문 생략 또는 reference 전달 가능).",
                        "WorldpayAccessCancelRequest",
                        "WorldpayAccessManagementResponse",
                        true,
                        true,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("cancelHref", "HATEOAS 취소 URL (cancelPayment.href)", sampleBase + "/cancellations", true)),
                        List.of(new DocLinkSpec("Manage Payments - Cancel", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments/cancel")),
                        List.of(
                                new PayloadPresetSpec("with_ref", "참조 번호 포함 취소", "취소 참조 번호 전달", "{\n  \"reference\": \"CANCEL-REF-01\"\n}"),
                                new PayloadPresetSpec("empty", "무바디 전액 취소", "요청 본문 없이 cancel(auth, cancelHref) 오버로드 호출", "")
                        )
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.partialCancel",
                        "WorldpayAccessManagementClient",
                        "partialCancel",
                        "WorldpayAccessManagementClient#partialCancel(BasicAuth, String, WorldpayAccessPartialCancelRequest)",
                        "미매입 승인 부분 취소 (Partial Cancel)",
                        "POST",
                        "{partialCancelHref}",
                        "_actions.partiallyCancelPayment.href 링크로 승인 잔액 중 일부를 취소합니다.",
                        "WorldpayAccessPartialCancelRequest",
                        "WorldpayAccessManagementResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("partialCancelHref", "HATEOAS 부분 취소 URL", sampleBase + "/partialCancellations", true)),
                        List.of(new DocLinkSpec("Manage Payments API", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "부분 승인 취소",
                                "GBP 5.00 승인 잔액 해제",
                                """
                                {
                                  "value": {
                                    "currency": "GBP",
                                    "amount": 500
                                  },
                                  "reference": "PART-CANCEL-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.refund",
                        "WorldpayAccessManagementClient",
                        "refund",
                        "WorldpayAccessManagementClient#refund(BasicAuth, String)",
                        "전액 환불 요청 (Full Refund)",
                        "POST",
                        "{refundHref}",
                        "_actions.refundPayment.href 링크로 매입 완료된 거래 전액 환불을 요청합니다.",
                        null,
                        "WorldpayAccessManagementResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("refundHref", "HATEOAS 전액 환불 URL (refundPayment.href)", sampleBase + "/refunds", true)),
                        List.of(new DocLinkSpec("Manage Payments API", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.partialRefund",
                        "WorldpayAccessManagementClient",
                        "partialRefund",
                        "WorldpayAccessManagementClient#partialRefund(BasicAuth, String, WorldpayAccessPartialRefundRequest)",
                        "부분 환불 요청 (Partial Refund)",
                        "POST",
                        "{partialRefundHref}",
                        "_actions.partiallyRefundPayment.href 링크로 매입 금액 중 일부를 환불합니다.",
                        "WorldpayAccessPartialRefundRequest",
                        "WorldpayAccessManagementResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("partialRefundHref", "HATEOAS 부분 환불 URL", sampleBase + "/partialRefunds", true)),
                        List.of(new DocLinkSpec("Manage Payments - Partial Refund", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments/partialrefund")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "부분 환불 요청",
                                "GBP 8.00 부분 환불",
                                """
                                {
                                  "value": {
                                    "currency": "GBP",
                                    "amount": 800
                                  },
                                  "reference": "PART-REFUND-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.reverse",
                        "WorldpayAccessManagementClient",
                        "reverse",
                        "WorldpayAccessManagementClient#reverse(BasicAuth, String)",
                        "결제 역거래 요청 (Reverse Payment)",
                        "POST",
                        "{reverseHref}",
                        "_actions.reversePayment.href 링크로 역거래(Reversal)를 요청합니다.",
                        null,
                        "WorldpayAccessManagementResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("reverseHref", "HATEOAS 역거래 URL (reversePayment.href)", sampleBase + "/reversals", true)),
                        List.of(new DocLinkSpec("Manage Payments API", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "worldpayaccess.incrementalAuthorize",
                        "WorldpayAccessManagementClient",
                        "incrementalAuthorize",
                        "WorldpayAccessManagementClient#incrementalAuthorize(BasicAuth, String, WorldpayAccessIncrementalAuthRequest)",
                        "증액 추가 승인 (Incremental Authorization)",
                        "POST",
                        "{incrementalAuthHref}",
                        "_actions.increaseAuthorizedAmount.href 링크로 기존 승인 금액을 증액 요청합니다.",
                        "WorldpayAccessIncrementalAuthRequest",
                        "WorldpayAccessPaymentResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("incrementalAuthHref", "HATEOAS 증액 승인 URL", sampleBase + "/incrementalAuthorizations", true)),
                        List.of(new DocLinkSpec("Manage Payments API", "https://docs.worldpay.com/access/products/payments/openapi/manage-payments")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "추가 승인 금액 요청",
                                "GBP 5.00 증액 승인",
                                """
                                {
                                  "value": {
                                    "currency": "GBP",
                                    "amount": 500
                                  }
                                }"""
                        ))
                )
        );

        return new PgProviderSpec(
                "worldpayaccess",
                "Worldpay Access",
                "월드페이 엑세스 (2024-06-01)",
                "JSON · HATEOAS · 3DS",
                "WP-Api-Version: 2024-06-01",
                "BASIC_USER_PASS",
                "Worldpay Access API Username / Password (BasicAuth)",
                "wp_access_entity_user",
                "wp_access_mock_pwd",
                "",
                null,
                null,
                "https://try.access.worldpay.com",
                "https://access.worldpay.com",
                true,
                "https://docs.worldpay.com/access/products/payments/openapi",
                "2024-06-01 버전의 카드 결제·Integrated 3DS(DDC/Challenge)와 HATEOAS _links/_actions 원문 URI 기반 사후관리를 지원합니다.",
                apis
        );
    }

    static PgProviderSpec worldpayWpg() {
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "worldpaywpg.authorize",
                        "WorldpayWpgPaymentClient",
                        "authorize",
                        "WorldpayWpgPaymentClient#authorize(BasicAuth, WorldpayWpgPaymentRequest, String)",
                        "XML Direct 카드·토큰 승인 요청 (<submit><order>)",
                        "POST",
                        "/jsp/merchant/xml/paymentService.jsp",
                        "paymentService v1.4 XML 원문 또는 WorldpayWpgPaymentRequest 레코드로 Direct 카드 승인·3DS Flex·토큰 발급을 실행합니다.",
                        "WorldpayWpgPaymentRequest",
                        "WorldpayWpgPaymentResponse",
                        true,
                        false,
                        true,
                        "Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("WPG Direct XML Quick Start", "https://docs.worldpay.com/apis/wpg/directintegration/quickstart"),
                                new DocLinkSpec("WPG 3DS Flex 가이드", "https://docs.worldpay.com/apis/wpg/directintegration/3ds2"),
                                new DocLinkSpec("WPG Shopper Tokens", "https://docs.worldpay.com/apis/wpg/tokenisation/createshoppertokens")
                        ),
                        List.of(
                                new PayloadPresetSpec(
                                        "card_3ds_flex",
                                        "Direct 카드 승인 + 3DS Flex + 토큰 발급",
                                        "카드 번호·CVC는 XML 전송 로그에서 <cardNumber>[MASKED]</cardNumber>로 마스킹됨",
                                        """
                                        {
                                          "merchantCode": "MERCHANT_KR_01",
                                          "orderCode": "ORD-WPG-20261227",
                                          "captureDelay": -1,
                                          "description": "EBP Global Card Order",
                                          "amount": {
                                            "currencyCode": "KRW",
                                            "exponent": 0,
                                            "value": 15000
                                          },
                                          "card": {
                                            "paymentTypeTag": "VISA-SSL",
                                            "cardNumber": "4444333322221111",
                                            "expiryDate": { "month": 12, "year": 2029 },
                                            "cardHolderName": "HONG GILDONG",
                                            "cvc": "123"
                                          },
                                          "session": {
                                            "shopperIpAddress": "203.0.113.10",
                                            "id": "SESS-WPG-20261227"
                                          },
                                          "shopper": {
                                            "shopperEmailAddress": "member@example.com",
                                            "authenticatedShopperId": "SHOPPER-101"
                                          },
                                          "createToken": {
                                            "tokenScope": "shopper",
                                            "tokenEventReference": "TOK-REF-01",
                                            "tokenReason": "Subscription Setup"
                                          },
                                          "threeDsFlex": {
                                            "dfReferenceId": "0_5b3f8d72-mock-ddc-session",
                                            "challengeWindowSize": "390x400",
                                            "challengePreference": "noPreference"
                                          }
                                        }""",
                                        """
                                        <?xml version="1.0" encoding="UTF-8"?>
                                        <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                        <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                          <submit>
                                            <order orderCode="ORD-WPG-20261227" captureDelay="-1">
                                              <description>EBP Global Card Order</description>
                                              <amount currencyCode="KRW" exponent="0" value="15000"/>
                                              <paymentDetails>
                                                <VISA-SSL>
                                                  <cardNumber>4444333322221111</cardNumber>
                                                  <expiryDate>
                                                    <date month="12" year="2029"/>
                                                  </expiryDate>
                                                  <cardHolderName>HONG GILDONG</cardHolderName>
                                                  <cvc>123</cvc>
                                                </VISA-SSL>
                                                <session shopperIPAddress="203.0.113.10" id="SESS-WPG-20261227"/>
                                              </paymentDetails>
                                              <shopper>
                                                <shopperEmailAddress>member@example.com</shopperEmailAddress>
                                                <authenticatedShopperID>SHOPPER-101</authenticatedShopperID>
                                              </shopper>
                                              <createToken tokenScope="shopper">
                                                <tokenEventReference>TOK-REF-01</tokenEventReference>
                                                <tokenReason>Subscription Setup</tokenReason>
                                              </createToken>
                                              <additional3DSData dfReferenceId="0_5b3f8d72-mock-ddc-session" challengeWindowSize="390x400" challengePreference="noPreference"/>
                                            </order>
                                          </submit>
                                        </paymentService>"""
                                ),
                                new PayloadPresetSpec(
                                        "token_mit",
                                        "저장 토큰 정기 과금 (TOKEN-SSL MIT)",
                                        "발급된 paymentTokenID와 schemeTransactionIdentifier로 정기결제 승인",
                                        """
                                        {
                                          "merchantCode": "MERCHANT_KR_01",
                                          "orderCode": "ORD-WPG-MIT-20261227",
                                          "captureDelay": 0,
                                          "description": "EBP Monthly Subscription",
                                          "amount": {
                                            "currencyCode": "KRW",
                                            "exponent": 0,
                                            "value": 15000
                                          },
                                          "tokenInstrument": {
                                            "tokenScope": "shopper",
                                            "paymentTokenId": "9958112233445566"
                                          },
                                          "storedCredentials": {
                                            "usage": "USED",
                                            "merchantInitiatedReason": "RECURRING",
                                            "schemeTransactionIdentifier": "019283746510293"
                                          },
                                          "shopper": {
                                            "authenticatedShopperId": "SHOPPER-101"
                                          }
                                        }""",
                                        """
                                        <?xml version="1.0" encoding="UTF-8"?>
                                        <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                        <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                          <submit>
                                            <order orderCode="ORD-WPG-MIT-20261227" captureDelay="0">
                                              <description>EBP Monthly Subscription</description>
                                              <amount currencyCode="KRW" exponent="0" value="15000"/>
                                              <paymentDetails>
                                                <TOKEN-SSL tokenScope="shopper">
                                                  <paymentTokenID>9958112233445566</paymentTokenID>
                                                </TOKEN-SSL>
                                                <storedCredentials usage="USED" merchantInitiatedReason="RECURRING">
                                                  <schemeTransactionIdentifier>019283746510293</schemeTransactionIdentifier>
                                                </storedCredentials>
                                              </paymentDetails>
                                              <shopper>
                                                <authenticatedShopperID>SHOPPER-101</authenticatedShopperID>
                                              </shopper>
                                            </order>
                                          </submit>
                                        </paymentService>"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "worldpaywpg.completeThreeDs",
                        "WorldpayWpgPaymentClient",
                        "completeThreeDs",
                        "WorldpayWpgPaymentClient#completeThreeDs(BasicAuth, WorldpayWpgThreeDsCompleteRequest, String)",
                        "3DS Challenge 완료 2차 요청 (<info3DSecure>)",
                        "POST",
                        "/jsp/merchant/xml/paymentService.jsp",
                        "1차 응답의 Set-Cookie(machine=...) 스티키 세션 쿠키와 함께 3DS 챌린지 완료(<completedAuthentication/>) XML을 제출합니다.",
                        "WorldpayWpgThreeDsCompleteRequest",
                        "WorldpayWpgPaymentResponse",
                        true,
                        false,
                        false,
                        null,
                        "machineCookie",
                        "3DS 스티키 세션 쿠키 (Cookie 헤더)",
                        "machine=01fe92bc",
                        List.of(),
                        List.of(new DocLinkSpec("WPG 3DS Flex Second Request", "https://docs.worldpay.com/apis/wpg/directintegration/3ds2")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "3DS Flex 2차 확정 XML",
                                "3DS Flex 챌린지 완료(<completedAuthentication/>) 또는 3DS1 <paResponse> 제출",
                                """
                                {
                                  "merchantCode": "MERCHANT_KR_01",
                                  "orderCode": "ORD-WPG-20261227",
                                  "sessionId": "SESS-WPG-20261227"
                                }""",
                                """
                                <?xml version="1.0" encoding="UTF-8"?>
                                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                  <submit>
                                    <order orderCode="ORD-WPG-20261227">
                                      <info3DSecure>
                                        <completedAuthentication/>
                                      </info3DSecure>
                                      <session id="SESS-WPG-20261227"/>
                                    </order>
                                  </submit>
                                </paymentService>"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpaywpg.capture",
                        "WorldpayWpgModificationClient",
                        "capture",
                        "WorldpayWpgModificationClient#capture(BasicAuth, WorldpayWpgCaptureRequest)",
                        "수동 매입 요청 (<modify><capture>)",
                        "POST",
                        "/jsp/merchant/xml/paymentService.jsp",
                        "AUTHORISED 상태 주문에 대해 전액 또는 부분 매입(<capture>) XML 명령을 전송합니다.",
                        "WorldpayWpgCaptureRequest",
                        "WorldpayWpgModificationResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("WPG Order Modification Requests", "https://docs.worldpay.com/apis/wpg/manage/modificationrequests")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "수동 매입 XML 요청",
                                "KRW 15,000 매입 요청",
                                """
                                {
                                  "merchantCode": "MERCHANT_KR_01",
                                  "orderCode": "ORD-WPG-20261227",
                                  "amount": {
                                    "currencyCode": "KRW",
                                    "exponent": 0,
                                    "value": 15000
                                  },
                                  "reference": "CAP-WPG-01"
                                }""",
                                """
                                <?xml version="1.0" encoding="UTF-8"?>
                                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                  <modify>
                                    <orderModification orderCode="ORD-WPG-20261227">
                                      <capture reference="CAP-WPG-01">
                                        <amount currencyCode="KRW" exponent="0" value="15000"/>
                                      </capture>
                                    </orderModification>
                                  </modify>
                                </paymentService>"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpaywpg.cancel",
                        "WorldpayWpgModificationClient",
                        "cancel",
                        "WorldpayWpgModificationClient#cancel(BasicAuth, WorldpayWpgCancelRequest)",
                        "미매입 승인 취소 (<modify><cancel>)",
                        "POST",
                        "/jsp/merchant/xml/paymentService.jsp",
                        "아직 매입되지 않은 AUTHORISED 주문을 취소(<cancel/>)합니다.",
                        "WorldpayWpgCancelRequest",
                        "WorldpayWpgModificationResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("WPG Order Modification Requests", "https://docs.worldpay.com/apis/wpg/manage/modificationrequests")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "전액 승인 취소 XML",
                                "<cancel/> 빈 요소로 전액 승인 취소",
                                """
                                {
                                  "merchantCode": "MERCHANT_KR_01",
                                  "orderCode": "ORD-WPG-20261227"
                                }""",
                                """
                                <?xml version="1.0" encoding="UTF-8"?>
                                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                  <modify>
                                    <orderModification orderCode="ORD-WPG-20261227">
                                      <cancel/>
                                    </orderModification>
                                  </modify>
                                </paymentService>"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpaywpg.refund",
                        "WorldpayWpgModificationClient",
                        "refund",
                        "WorldpayWpgModificationClient#refund(BasicAuth, WorldpayWpgRefundRequest)",
                        "매입 주문 환불 (<modify><refund>)",
                        "POST",
                        "/jsp/merchant/xml/paymentService.jsp",
                        "CAPTURED 상태 주문에 대해 부분 또는 전액 환불(<refund>) XML을 요청합니다.",
                        "WorldpayWpgRefundRequest",
                        "WorldpayWpgModificationResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("WPG Order Modification Requests", "https://docs.worldpay.com/apis/wpg/manage/modificationrequests")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "부분 환불 XML 요청",
                                "KRW 5,000 환불 요청",
                                """
                                {
                                  "merchantCode": "MERCHANT_KR_01",
                                  "orderCode": "ORD-WPG-20261227",
                                  "amount": {
                                    "currencyCode": "KRW",
                                    "exponent": 0,
                                    "value": 5000
                                  },
                                  "reference": "RF-WPG-01"
                                }""",
                                """
                                <?xml version="1.0" encoding="UTF-8"?>
                                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                  <modify>
                                    <orderModification orderCode="ORD-WPG-20261227">
                                      <refund reference="RF-WPG-01">
                                        <amount currencyCode="KRW" exponent="0" value="5000"/>
                                      </refund>
                                    </orderModification>
                                  </modify>
                                </paymentService>"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpaywpg.cancelOrRefund",
                        "WorldpayWpgModificationClient",
                        "cancelOrRefund",
                        "WorldpayWpgModificationClient#cancelOrRefund(BasicAuth, WorldpayWpgCancelOrRefundRequest)",
                        "자동 취소·환불 분기 (<modify><cancelOrRefund>)",
                        "POST",
                        "/jsp/merchant/xml/paymentService.jsp",
                        "매입 여부에 따라 WPG가 자동으로 승인 취소 또는 전액 환불(<cancelOrRefund/>)을 수행하도록 요청합니다.",
                        "WorldpayWpgCancelOrRefundRequest",
                        "WorldpayWpgModificationResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("WPG Order Modification Requests", "https://docs.worldpay.com/apis/wpg/manage/modificationrequests")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "cancelOrRefund XML 요청",
                                "주문 매입 전/후 상태 자동 분기 취소·환불",
                                """
                                {
                                  "merchantCode": "MERCHANT_KR_01",
                                  "orderCode": "ORD-WPG-20261227"
                                }""",
                                """
                                <?xml version="1.0" encoding="UTF-8"?>
                                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                  <modify>
                                    <orderModification orderCode="ORD-WPG-20261227">
                                      <cancelOrRefund/>
                                    </orderModification>
                                  </modify>
                                </paymentService>"""
                        ))
                ),
                new ApiEndpointSpec(
                        "worldpaywpg.inquireOrder",
                        "WorldpayWpgModificationClient",
                        "inquireOrder",
                        "WorldpayWpgModificationClient#inquireOrder(BasicAuth, WorldpayWpgOrderInquiryRequest)",
                        "주문 상태 단건 조회 (<inquiry><orderInquiry>)",
                        "POST",
                        "/jsp/merchant/xml/paymentService.jsp",
                        "주문 코드로 WPG 원장의 최신 <orderStatus> XML(AUTHORISED, CAPTURED, REFUSED 등)을 조회합니다.",
                        "WorldpayWpgOrderInquiryRequest",
                        "WorldpayWpgPaymentResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("WPG Order Inquiry Requests", "https://docs.worldpay.com/apis/wpg/manage/inquiryrequests")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "주문 상태 조회 XML",
                                "<inquiry><orderInquiry orderCode=\"...\"/></inquiry> 조회",
                                """
                                {
                                  "merchantCode": "MERCHANT_KR_01",
                                  "orderCode": "ORD-WPG-20261227"
                                }""",
                                """
                                <?xml version="1.0" encoding="UTF-8"?>
                                <!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">
                                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                                  <inquiry>
                                    <orderInquiry orderCode="ORD-WPG-20261227"/>
                                  </inquiry>
                                </paymentService>"""
                        ))
                )
        );

        return new PgProviderSpec(
                "worldpaywpg",
                "Worldpay WPG",
                "월드페이 WPG (XML Direct)",
                "XML Direct v1.4",
                "Content-Type: text/xml; charset=UTF-8",
                "BASIC_USER_PASS",
                "WPG XML Username / XML Password (BasicAuth)",
                "WPG_XML_MERCHANT_USER",
                "wpg_xml_mock_pwd",
                "",
                null,
                null,
                "https://secure-test.worldpay.com",
                "https://secure.worldpay.com",
                true,
                "https://docs.worldpay.com/apis/wpg",
                "paymentService v1.4 XML 원문 편집·응답 XML 확인과 Java 불변 record DTO 매핑을 모두 지원하며 XXE 차단 StAX/DOM 코덱으로 통신합니다.",
                apis
        );
    }
}
