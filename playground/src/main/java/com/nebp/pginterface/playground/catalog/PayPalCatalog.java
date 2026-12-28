package com.nebp.pginterface.playground.catalog;

import com.nebp.pginterface.playground.catalog.CatalogModels.ApiEndpointSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.DocLinkSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PathParamSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PayloadPresetSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import java.util.List;

/**
 * 페이팔(PayPal — JavaScript Web SDK v6 백엔드 직연동: OAuth2 client_token · Orders v2 · Payments v2 · Vault v3)
 * 프로바이더의 19개 전체 API 카탈로그와 JSON 에디터 샘플 페이로드를 정의합니다.
 */
final class PayPalCatalog {

    private PayPalCatalog() {
    }

    static PgProviderSpec payPal() {
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "paypal.issueToken",
                        "PayPalAuthClient",
                        "issueToken",
                        "PayPalAuthClient#issueToken(BasicAuth, PayPalOAuthTokenRequest)",
                        "OAuth2 서버 토큰 & Web SDK v6 client_token 발급 (Issue Token)",
                        "POST",
                        "/v1/oauth2/token",
                        "BasicAuth(clientId:clientSecret)와 Form-UrlEncoded로 백엔드 호출용 access_token 또는 프론트엔드 Web SDK v6 createInstance({ clientToken })용 브라우저 안전 client_token을 발급합니다.",
                        "PayPalOAuthTokenRequest",
                        "PayPalOAuthTokenResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("Set up JavaScript SDK v6", "https://developer.paypal.com/sdk/js/set-up"),
                                new DocLinkSpec("OAuth 2.0 Access Token API", "https://developer.paypal.com/api/rest/authentication/")
                        ),
                        List.of(
                                new PayloadPresetSpec(
                                        "sdk_v6_client_token",
                                        "Web SDK v6 브라우저 안전 client_token 발급",
                                        "response_type=client_token & intent=sdk_init & 도메인 바인딩",
                                        """
                                        {
                                          "grant_type": "client_credentials",
                                          "response_type": "client_token",
                                          "intent": "sdk_init",
                                          "domains": [
                                            "pay.example.com",
                                            "shop.example.com"
                                          ]
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "server_access_token",
                                        "백엔드 REST API 서버 access_token 발급",
                                        "Orders v2 · Payments v2 · Vault v3 호출용 Bearer 토큰 발급",
                                        """
                                        {
                                          "grant_type": "client_credentials"
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "paypal.createOrder",
                        "PayPalOrderClient",
                        "createOrder",
                        "PayPalOrderClient#createOrder(HttpAuth, PayPalOrderCreateRequest, String)",
                        "주문 생성 — Web SDK v6 · Card Fields · Vault 정기결제 (Create Order v2)",
                        "POST",
                        "/v2/checkout/orders",
                        "Web SDK v6 createOrder() 콜백용 주문(orderId 반환), Card Fields 주문 또는 Vault에 저장된 vault_id 기반 정기과금(MIT) 주문을 생성합니다.",
                        "PayPalOrderCreateRequest",
                        "PayPalOrderResponse",
                        true,
                        false,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("Create Order (Orders v2)", "https://developer.paypal.com/api/orders/v2/#orders_create"),
                                new DocLinkSpec("Web SDK v6 Integration", "https://developer.paypal.com/sdk/js/set-up")
                        ),
                        List.of(
                                new PayloadPresetSpec(
                                        "web_sdk_v6_checkout",
                                        "Web SDK v6 표준 PayPal / Pay Later 주문 생성",
                                        "USD 25.00 CAPTURE 주문 생성 (프론트엔드에 { orderId: id } 전달)",
                                        """
                                        {
                                          "intent": "CAPTURE",
                                          "purchase_units": [
                                            {
                                              "reference_id": "default",
                                              "invoice_id": "INV-PP-20261228-01",
                                              "description": "EBP Global Cloud Plan (1 Month)",
                                              "amount": {
                                                "currency_code": "USD",
                                                "value": "25.00"
                                              }
                                            }
                                          ],
                                          "payment_source": {
                                            "paypal": {
                                              "experience_context": {
                                                "brand_name": "EBP Global Store",
                                                "locale": "en-US",
                                                "shipping_preference": "NO_SHIPPING",
                                                "user_action": "PAY_NOW",
                                                "return_url": "https://pay.example.com/paypal/return",
                                                "cancel_url": "https://pay.example.com/paypal/cancel"
                                              }
                                            }
                                          }
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "vault_mit_charge",
                                        "저장된 Vault 토큰(vault_id) 서버 주도 정기과금 (MIT)",
                                        "구매자 개입 없이 저장된 vault_id로 즉시 CAPTURE 과금 (PayPal-Request-Id 필수)",
                                        """
                                        {
                                          "intent": "CAPTURE",
                                          "purchase_units": [
                                            {
                                              "reference_id": "default",
                                              "invoice_id": "INV-PP-MIT-20261228-01",
                                              "description": "EBP Pro Monthly Renewal",
                                              "amount": {
                                                "currency_code": "USD",
                                                "value": "19.99"
                                              }
                                            }
                                          ],
                                          "payment_source": {
                                            "paypal": {
                                              "vault_id": "vault_pm_tok_mock_20261228"
                                            }
                                          }
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "card_fields_3ds",
                                        "Web SDK v6 Card Fields 주문 (3DS SCA_WHEN_REQUIRED)",
                                        "프론트엔드 cardSession.submit(orderId) 연동용 카드 주문",
                                        """
                                        {
                                          "intent": "CAPTURE",
                                          "purchase_units": [
                                            {
                                              "reference_id": "default",
                                              "invoice_id": "INV-PP-CARD-20261228-01",
                                              "amount": {
                                                "currency_code": "USD",
                                                "value": "49.00"
                                              }
                                            }
                                          ],
                                          "payment_source": {
                                            "card": {
                                              "verification_method": "SCA_WHEN_REQUIRED"
                                            }
                                          }
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "paypal.getOrder",
                        "PayPalOrderClient",
                        "getOrder",
                        "PayPalOrderClient#getOrder(HttpAuth, String)",
                        "주문 단건 상태·매입 내역 조회 (Show Order Details v2)",
                        "GET",
                        "/v2/checkout/orders/{orderId}",
                        "주문 상태(CREATED, APPROVED, COMPLETED, PAYER_ACTION_REQUIRED) 및 하위 매입·승인 결과를 조회합니다(타임아웃 미확정 대사 용도).",
                        null,
                        "PayPalOrderResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("orderId", "PayPal Order ID", "5O190127TN364715T", false)),
                        List.of(new DocLinkSpec("Show Order Details (Orders v2)", "https://developer.paypal.com/api/orders/v2/#orders_get")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.updateOrder",
                        "PayPalOrderClient",
                        "updateOrder",
                        "PayPalOrderClient#updateOrder(HttpAuth, String, PayPalOrderUpdateRequest)",
                        "주문 부분 수정 — RFC 6902 JSON Patch (Update Order v2)",
                        "PATCH",
                        "/v2/checkout/orders/{orderId}",
                        "CREATED 또는 APPROVED 상태 주문의 금액·배송비·송장번호 등을 RFC 6902 JSON Patch 배열로 갱신합니다(204 No Content).",
                        "PayPalOrderUpdateRequest",
                        "void (204 No Content)",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("orderId", "PayPal Order ID", "5O190127TN364715T", false)),
                        List.of(new DocLinkSpec("Update Order (Orders v2)", "https://developer.paypal.com/api/orders/v2/#orders_patch")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "주문 총액 갱신 (JSON Patch replace)",
                                "와이어에는 최상위 JSON Patch 배열 [ ... ] 로 전송됨",
                                """
                                {
                                  "operations": [
                                    {
                                      "op": "replace",
                                      "path": "/purchase_units/@reference_id=='default'/amount",
                                      "value": {
                                        "currency_code": "USD",
                                        "value": "30.00"
                                      }
                                    }
                                  ]
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "paypal.authorizeOrder",
                        "PayPalOrderClient",
                        "authorizeOrder",
                        "PayPalOrderClient#authorizeOrder(HttpAuth, String, PayPalOrderActionRequest, String)",
                        "주문 선승인 확정 (Authorize Order v2)",
                        "POST",
                        "/v2/checkout/orders/{orderId}/authorize",
                        "AUTHORIZE 의도로 생성되어 구매자 승인을 마친 주문에 대해 자금 홀드(기본 29일 유효)를 확정합니다.",
                        "PayPalOrderActionRequest",
                        "PayPalOrderResponse",
                        true,
                        true,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("orderId", "PayPal Order ID", "5O190127TN364715T", false)),
                        List.of(new DocLinkSpec("Authorize Payment for Order", "https://developer.paypal.com/api/orders/v2/#orders_authorize")),
                        List.of(new PayloadPresetSpec("empty", "기본 무바디 주문 승인 ({})", "구매자 승인 완료 주문 선승인 확정", "{}"))
                ),
                new ApiEndpointSpec(
                        "paypal.captureOrder",
                        "PayPalOrderClient",
                        "captureOrder",
                        "PayPalOrderClient#captureOrder(HttpAuth, String, PayPalOrderActionRequest, String)",
                        "주문 매입 확정 — Web SDK v6 onApprove (Capture Order v2)",
                        "POST",
                        "/v2/checkout/orders/{orderId}/capture",
                        "Web SDK v6 onApprove({ orderId }) 또는 Card Fields submit() 완료 후 서버에서 최종 매입을 확정하고 수수료 분해를 수신합니다.",
                        "PayPalOrderActionRequest",
                        "PayPalOrderResponse",
                        true,
                        true,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("orderId", "PayPal Order ID", "5O190127TN364715T", false)),
                        List.of(
                                new DocLinkSpec("Capture Payment for Order", "https://developer.paypal.com/api/orders/v2/#orders_capture"),
                                new DocLinkSpec("Card Fields Web SDK v6", "https://developer.paypal.com/expanded/card-fields")
                        ),
                        List.of(new PayloadPresetSpec("empty", "기본 주문 매입 확정 ({})", "Web SDK v6 onApprove 직후 매입 확정", "{}"))
                ),
                new ApiEndpointSpec(
                        "paypal.getAuthorization",
                        "PayPalPaymentClient",
                        "getAuthorization",
                        "PayPalPaymentClient#getAuthorization(HttpAuth, String)",
                        "선승인(Authorization) 단건 조회 (Payments v2)",
                        "GET",
                        "/v2/payments/authorizations/{authorizationId}",
                        "선승인 거래의 현재 상태(CREATED, CAPTURED, VOIDED, EXPIRED)와 만료 시각을 조회합니다.",
                        null,
                        "PayPalAuthorizationResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("authorizationId", "Authorization ID", "0VF52814937998046", false)),
                        List.of(new DocLinkSpec("Show Authorized Payment Details", "https://developer.paypal.com/api/payments/v2/#authorizations_get")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.captureAuthorization",
                        "PayPalPaymentClient",
                        "captureAuthorization",
                        "PayPalPaymentClient#captureAuthorization(HttpAuth, String, PayPalAuthorizationCaptureRequest, String)",
                        "선승인 건 전액·부분 매입 (Capture Authorization v2)",
                        "POST",
                        "/v2/payments/authorizations/{authorizationId}/capture",
                        "선승인(Authorization)으로 홀드된 금액을 전액 또는 부분 매입 확정합니다.",
                        "PayPalAuthorizationCaptureRequest",
                        "PayPalCaptureResponse",
                        true,
                        true,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("authorizationId", "Authorization ID", "0VF52814937998046", false)),
                        List.of(new DocLinkSpec("Capture Authorized Payment", "https://developer.paypal.com/api/payments/v2/#authorizations_capture")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "선승인 최종 매입",
                                "USD 25.00 최종 매입 (final_capture=true)",
                                """
                                {
                                  "amount": {
                                    "currency_code": "USD",
                                    "value": "25.00"
                                  },
                                  "final_capture": true,
                                  "note_to_payer": "Order shipped and captured"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "paypal.reauthorizeAuthorization",
                        "PayPalPaymentClient",
                        "reauthorizeAuthorization",
                        "PayPalPaymentClient#reauthorizeAuthorization(HttpAuth, String, PayPalReauthorizeRequest, String)",
                        "선승인 명예기간 재승인 (Reauthorize Payment v2)",
                        "POST",
                        "/v2/payments/authorizations/{authorizationId}/reauthorize",
                        "3일 명예 기간(Honor Period)이 지난 선승인 건을 재승인하여 지급 보장을 갱신합니다.",
                        "PayPalReauthorizeRequest",
                        "PayPalAuthorizationResponse",
                        true,
                        true,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("authorizationId", "Authorization ID", "0VF52814937998046", false)),
                        List.of(new DocLinkSpec("Reauthorize Authorized Payment", "https://developer.paypal.com/api/payments/v2/#authorizations_reauthorize")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "선승인 금액 재승인",
                                "USD 25.00 재승인 요청",
                                """
                                {
                                  "amount": {
                                    "currency_code": "USD",
                                    "value": "25.00"
                                  }
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "paypal.voidAuthorization",
                        "PayPalPaymentClient",
                        "voidAuthorization",
                        "PayPalPaymentClient#voidAuthorization(HttpAuth, String, String)",
                        "선승인 취소 / 홀드 해제 (Void Authorization v2)",
                        "POST",
                        "/v2/payments/authorizations/{authorizationId}/void",
                        "매입 전 선승인(Authorization) 건을 취소하여 구매자 한도 홀드를 해제합니다(204 No Content).",
                        null,
                        "void (204 No Content)",
                        false,
                        false,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("authorizationId", "Authorization ID", "0VF52814937998046", false)),
                        List.of(new DocLinkSpec("Void Authorized Payment", "https://developer.paypal.com/api/payments/v2/#authorizations_void")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.getCapture",
                        "PayPalPaymentClient",
                        "getCapture",
                        "PayPalPaymentClient#getCapture(HttpAuth, String)",
                        "매입(Capture) 단건 상세·수수료 조회 (Payments v2)",
                        "GET",
                        "/v2/payments/captures/{captureId}",
                        "매입 완료 거래의 상태 및 페이팔 수수료·순정산액(seller_receivable_breakdown)을 조회합니다.",
                        null,
                        "PayPalCaptureResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("captureId", "Capture ID", "2GG279541U471931P", false)),
                        List.of(new DocLinkSpec("Show Captured Payment Details", "https://developer.paypal.com/api/payments/v2/#captures_get")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.refundCapture",
                        "PayPalPaymentClient",
                        "refundCapture",
                        "PayPalPaymentClient#refundCapture(HttpAuth, String, PayPalRefundRequest, String)",
                        "매입 건 전액·부분 환불 (Refund Capture v2)",
                        "POST",
                        "/v2/payments/captures/{captureId}/refund",
                        "매입 완료된 결제(capture_id)를 전액(amount 생략) 또는 부분 환불합니다.",
                        "PayPalRefundRequest",
                        "PayPalRefundResponse",
                        true,
                        true,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("captureId", "Capture ID", "2GG279541U471931P", false)),
                        List.of(new DocLinkSpec("Refund Captured Payment", "https://developer.paypal.com/api/payments/v2/#captures_refund")),
                        List.of(
                                new PayloadPresetSpec(
                                        "full_refund",
                                        "매입 전액 환불",
                                        "amount 생략 시 매입 전액 환불",
                                        """
                                        {
                                          "note_to_payer": "Full refund requested by customer"
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "partial_refund",
                                        "매입 부분 환불",
                                        "USD 10.00 부분 환불",
                                        """
                                        {
                                          "amount": {
                                            "currency_code": "USD",
                                            "value": "10.00"
                                          },
                                          "invoice_id": "REF-PP-20261228-01",
                                          "note_to_payer": "Partial item return refund"
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "paypal.getRefund",
                        "PayPalPaymentClient",
                        "getRefund",
                        "PayPalPaymentClient#getRefund(HttpAuth, String)",
                        "환불(Refund) 단건 상세 조회 (Payments v2)",
                        "GET",
                        "/v2/payments/refunds/{refundId}",
                        "환불 거래의 완료 상태와 seller_payable_breakdown을 조회합니다.",
                        null,
                        "PayPalRefundResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("refundId", "Refund ID", "1JU08902781691411", false)),
                        List.of(new DocLinkSpec("Show Refund Details", "https://developer.paypal.com/api/payments/v2/#refunds_get")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.createSetupToken",
                        "PayPalVaultClient",
                        "createSetupToken",
                        "PayPalVaultClient#createSetupToken(HttpAuth, PayPalSetupTokenCreateRequest, String)",
                        "Vault 임시 설정 토큰 생성 — Web SDK v6 무결제 저장 (Create Setup Token v3)",
                        "POST",
                        "/v3/vault/setup-tokens",
                        "Web SDK v6 createPayPalSavePaymentSession(VAULT_WITHOUT_PAYMENT) 또는 카드 저장을 시작할 setupToken을 생성합니다.",
                        "PayPalSetupTokenCreateRequest",
                        "PayPalSetupTokenResponse",
                        true,
                        false,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("Save PayPal with JS SDK v6", "https://developer.paypal.com/sdk/save-without-purchase/paypal"),
                                new DocLinkSpec("Create Setup Token (Vault v3)", "https://developer.paypal.com/api/payment-tokens/v3/#setup-tokens_create")
                        ),
                        List.of(
                                new PayloadPresetSpec(
                                        "paypal_wallet_vault",
                                        "Web SDK v6 PayPal 지갑 무결제 저장 Setup Token",
                                        "createPayPalSavePaymentSession 연동용 Setup Token 생성",
                                        """
                                        {
                                          "customer": {
                                            "merchant_customer_id": "EBP-MEMBER-20261228"
                                          },
                                          "payment_source": {
                                            "paypal": {
                                              "description": "EBP Pro Monthly Subscription",
                                              "usage_type": "MERCHANT",
                                              "usage_pattern": "IMMEDIATE",
                                              "customer_type": "CONSUMER",
                                              "permit_multiple_payment_tokens": false,
                                              "experience_context": {
                                                "brand_name": "EBP Global Store",
                                                "return_url": "https://pay.example.com/paypal/vault-return",
                                                "cancel_url": "https://pay.example.com/paypal/vault-cancel",
                                                "vault_instruction": "ON_PAYER_APPROVAL"
                                              }
                                            }
                                          }
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "card_vault",
                                        "Web SDK v6 카드 무결제 저장 Setup Token",
                                        "3DS SCA_WHEN_REQUIRED 카드 Vault Setup Token 생성",
                                        """
                                        {
                                          "customer": {
                                            "merchant_customer_id": "EBP-MEMBER-20261228"
                                          },
                                          "payment_source": {
                                            "card": {
                                              "verification_method": "SCA_WHEN_REQUIRED",
                                              "experience_context": {
                                                "return_url": "https://pay.example.com/paypal/card-vault-return",
                                                "cancel_url": "https://pay.example.com/paypal/card-vault-cancel"
                                              }
                                            }
                                          }
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "paypal.getSetupToken",
                        "PayPalVaultClient",
                        "getSetupToken",
                        "PayPalVaultClient#getSetupToken(HttpAuth, String)",
                        "Vault Setup Token 승인 상태 조회 (Get Setup Token v3)",
                        "GET",
                        "/v3/vault/setup-tokens/{setupTokenId}",
                        "임시 Vault Setup Token의 구매자 승인 상태를 조회합니다.",
                        null,
                        "PayPalSetupTokenResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("setupTokenId", "Setup Token ID", "44B624267N824670N", false)),
                        List.of(new DocLinkSpec("Retrieve Setup Token (Vault v3)", "https://developer.paypal.com/api/payment-tokens/v3/#setup-tokens_get")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.createPaymentToken",
                        "PayPalVaultClient",
                        "createPaymentToken",
                        "PayPalVaultClient#createPaymentToken(HttpAuth, PayPalPaymentTokenCreateRequest, String)",
                        "영구 Vault 결제수단 토큰 발급 (Create Payment Token v3)",
                        "POST",
                        "/v3/vault/payment-tokens",
                        "Web SDK v6 onApprove({ vaultSetupToken })로 승인된 setupToken을 정기결제용 영구 payment_token으로 교환합니다(응답 id는 toString() 마스킹).",
                        "PayPalPaymentTokenCreateRequest",
                        "PayPalPaymentTokenResponse",
                        true,
                        false,
                        true,
                        "PayPal-Request-Id",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("Create Payment Token (Vault v3)", "https://developer.paypal.com/api/payment-tokens/v3/#payment-tokens_create"),
                                new DocLinkSpec("Save PayPal with JS SDK v6", "https://developer.paypal.com/sdk/save-without-purchase/paypal")
                        ),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "승인된 Setup Token → 영구 Payment Token 교환",
                                "type=SETUP_TOKEN 소스로 영구 토큰 및 customer.id 발급",
                                """
                                {
                                  "payment_source": {
                                    "token": {
                                      "id": "44B624267N824670N",
                                      "type": "SETUP_TOKEN"
                                    }
                                  }
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "paypal.getPaymentToken",
                        "PayPalVaultClient",
                        "getPaymentToken",
                        "PayPalVaultClient#getPaymentToken(HttpAuth, String)",
                        "영구 Vault 결제수단 토큰 단건 조회 (Get Payment Token v3)",
                        "GET",
                        "/v3/vault/payment-tokens/{paymentTokenId}",
                        "저장된 영구 Vault 결제수단 토큰 상세를 조회합니다(경로 내 토큰 ID는 SDK 로그에서 /v3/vault/payment-tokens/[MASKED] 처리).",
                        null,
                        "PayPalPaymentTokenResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentTokenId", "Payment Token ID", "vault_pm_tok_mock_20261228", false)),
                        List.of(new DocLinkSpec("Retrieve Payment Token (Vault v3)", "https://developer.paypal.com/api/payment-tokens/v3/#payment-tokens_get")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.listCustomerPaymentTokens",
                        "PayPalVaultClient",
                        "listCustomerPaymentTokens",
                        "PayPalVaultClient#listCustomerPaymentTokens(HttpAuth, String)",
                        "고객별 저장 Vault 결제수단 목록 조회 (List Customer Payment Tokens v3)",
                        "GET",
                        "/v3/vault/payment-tokens?customer_id={customerId}",
                        "페이팔 customer.id에 연결된 모든 영구 결제수단 토큰 목록을 조회합니다.",
                        null,
                        "PayPalCustomerPaymentTokensResponse",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("customerId", "PayPal Customer ID (customer.id)", "customer_4029352050", false)),
                        List.of(new DocLinkSpec("List All Payment Tokens (Vault v3)", "https://developer.paypal.com/api/payment-tokens/v3/#customer_payment-tokens_get")),
                        List.of()
                ),
                new ApiEndpointSpec(
                        "paypal.deletePaymentToken",
                        "PayPalVaultClient",
                        "deletePaymentToken",
                        "PayPalVaultClient#deletePaymentToken(HttpAuth, String)",
                        "영구 Vault 결제수단 토큰 해지·삭제 (Delete Payment Token v3)",
                        "DELETE",
                        "/v3/vault/payment-tokens/{paymentTokenId}",
                        "저장된 영구 Vault 결제수단 토큰을 삭제합니다(204 No Content, 경로 토큰 자동 마스킹).",
                        null,
                        "void (204 No Content)",
                        false,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentTokenId", "Payment Token ID", "vault_pm_tok_mock_20261228", false)),
                        List.of(new DocLinkSpec("Delete Payment Token (Vault v3)", "https://developer.paypal.com/api/payment-tokens/v3/#payment-tokens_delete")),
                        List.of()
                )
        );

        return new PgProviderSpec(
                "paypal",
                "PayPal",
                "페이팔 직연동 (Web SDK v6 · Orders v2 · Payments v2 · Vault v3)",
                "JSON + OAuth2 Form",
                "Web SDK v6 · Prefer: return=representation",
                "PAYPAL_HYBRID",
                "OAuth2 BasicAuth(clientId:secret) & REST BearerAuth(accessToken)",
                "AePayPalMockClientId2026",
                "EPayPalMockClientSecret2026",
                "A21AA_MOCK_PAYPAL_SERVER_ACCESS_TOKEN_2026",
                "PayPal-Partner-Attribution-Id",
                "선택: 파트너 BN Code (예: EBP_MP_BN_CODE)",
                "https://api-m.sandbox.paypal.com",
                "https://api-m.paypal.com",
                true,
                "https://developer.paypal.com/sdk/js/set-up",
                "JavaScript Web SDK v6 브라우저 안전 client_token/서버 OAuth2 토큰 발급, Orders v2 주문·승인·매입, Payments v2 매입·취소·환불, Vault v3 정기결제 토큰 1:1 SDK",
                apis
        );
    }
}
